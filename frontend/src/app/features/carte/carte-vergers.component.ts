import { CommonModule } from '@angular/common';
import {
  AfterViewInit,
  Component,
  ElementRef,
  inject,
  OnDestroy,
  OnInit,
  signal,
  ViewChild,
} from '@angular/core';
import * as L from 'leaflet';
import { AlerteResponse } from '../../core/models/alerte.model';
import { PressoirResponse } from '../../core/models/tournee.model';
import { VergerResponse } from '../../core/models/verger.model';
import { AlerteService } from '../../core/services/alerte.service';
import { AuthService } from '../../core/services/auth.service';
import { TourneeService } from '../../core/services/tournee.service';
import { VergerService } from '../../core/services/verger.service';

@Component({
  selector: 'app-carte-vergers',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './carte-vergers.component.html',
  styleUrl: './carte-vergers.component.scss',
})
export class CarteVergersComponent implements OnInit, AfterViewInit, OnDestroy {
  @ViewChild('mapContainer', { static: true }) mapContainer!: ElementRef<HTMLDivElement>;

  private readonly vergerService = inject(VergerService);
  private readonly alerteService = inject(AlerteService);
  private readonly tourneeService = inject(TourneeService);
  readonly authService = inject(AuthService);

  readonly vergers = signal<VergerResponse[]>([]);
  readonly alertes = signal<AlerteResponse[]>([]);
  readonly pressoirs = signal<PressoirResponse[]>([]);
  readonly selectedVerger = signal<VergerResponse | null>(null);
  readonly errorMessage = signal<string | null>(null);

  private map: L.Map | null = null;
  private layerGroup: L.LayerGroup | null = null;

  ngOnInit(): void {
    this.chargerDonnees();
  }

  ngAfterViewInit(): void {
    this.initMap();
  }

  ngOnDestroy(): void {
    this.map?.remove();
    this.map = null;
  }

  chargerDonnees(): void {
    this.vergerService.listerVergersPourCarte().subscribe({
      next: (list) => {
        this.vergers.set(list);
        this.renderMarkers();
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Impossible de charger les vergers.');
      },
    });

    const isRC = this.authService.hasRole(['RESPONSABLE_COLLECTE']);
    const alerteObs = isRC
      ? this.alerteService.listerAlertes()
      : this.alerteService.listerMesAlertes();

    alerteObs.subscribe({
      next: (list) => {
        this.alertes.set(list.filter((a) => a.statut !== 'CLOTUREE'));
        this.renderMarkers();
      },
      error: () => {},
    });

    if (isRC) {
      this.tourneeService.listerPressoirs().subscribe({
        next: (list) => {
          this.pressoirs.set(list);
          this.renderMarkers();
        },
        error: () => {},
      });
    }
  }

  focusVerger(v: VergerResponse): void {
    this.selectedVerger.set(v);
    if (this.map && v.localisation) {
      this.map.setView([v.localisation.latitude, v.localisation.longitude], 13, {
        animate: true,
      });
    }
  }

  private initMap(): void {
    this.map = L.map(this.mapContainer.nativeElement, {
      center: [34.74, 10.76],
      zoom: 9,
    });

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap',
      maxZoom: 18,
    }).addTo(this.map);

    this.layerGroup = L.layerGroup().addTo(this.map);
    this.renderMarkers();
    setTimeout(() => this.map?.invalidateSize(), 150);
  }

  private renderMarkers(): void {
    if (!this.map || !this.layerGroup) {
      return;
    }
    this.layerGroup.clearLayers();
    const bounds: L.LatLngExpression[] = [];

    for (const v of this.vergers()) {
      if (!v.localisation) {
        continue;
      }
      const pos: L.LatLngExpression = [v.localisation.latitude, v.localisation.longitude];
      bounds.push(pos);

      const color = this.colorForStatut(v.statut?.valeur);
      const parcellesHtml = v.parcelles
        .map((p) => `<li>${p.code} · ${p.variete?.nom ?? '-'} (${p.superficie} ha)</li>`)
        .join('');

      const marker = L.circleMarker(pos, {
        radius: 9,
        color: '#1f2a1c',
        weight: 2,
        fillColor: color,
        fillOpacity: 0.9,
      });

      marker.bindPopup(
        `<strong>${v.code} — ${v.nom}</strong><br/>` +
          `Statut : ${v.statut?.valeur ?? 'NON_MUR'}<br/>` +
          `${v.superficie} ha · ${v.nbArbres} arbres` +
          (parcellesHtml ? `<ul>${parcellesHtml}</ul>` : '')
      );
      marker.on('click', () => this.selectedVerger.set(v));
      marker.addTo(this.layerGroup);
    }

    for (const a of this.alertes()) {
      if (!a.position) {
        continue;
      }
      const pos: L.LatLngExpression = [a.position.latitude, a.position.longitude];
      bounds.push(pos);

      const marker = L.circleMarker(pos, {
        radius: 8,
        color: '#7d1d14',
        weight: 2,
        fillColor: '#dc2626',
        fillOpacity: 0.9,
      });

      marker.bindPopup(
        `<strong>Alerte ${a.type}</strong> (${a.statut})<br/>` +
          `Verger : ${a.verger.code} — ${a.verger.nom}<br/>` +
          (a.description ? `${a.description}` : '')
      );
      marker.addTo(this.layerGroup);
    }

    if (bounds.length > 0) {
      this.map.fitBounds(L.latLngBounds(bounds), { padding: [30, 30], maxZoom: 13 });
    }
  }

  private colorForStatut(statut?: string): string {
    switch (statut) {
      case 'MATURE':
        return '#4f772d';
      case 'EN_RECOLTE':
        return '#d97706';
      case 'RECOLTE':
        return '#2563eb';
      default:
        return '#64748b';
    }
  }
}
