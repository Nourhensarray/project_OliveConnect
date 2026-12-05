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
import { CarteEnvironsResponse } from '../../core/models/carte.model';
import { PressoirResponse } from '../../core/models/tournee.model';
import { VergerCarteResponse } from '../../core/models/verger.model';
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

  readonly vergers = signal<VergerCarteResponse[]>([]);
  readonly alertes = signal<AlerteResponse[]>([]);
  readonly pressoirs = signal<PressoirResponse[]>([]);
  readonly selectedVerger = signal<VergerCarteResponse | null>(null);
  readonly errorMessage = signal<string | null>(null);
  readonly chargementCarte = signal(false);
  readonly rayonKm = signal(10);
  readonly environs = signal<{ meteo: CarteEnvironsResponse['meteo']; alertes: CarteEnvironsResponse['alertes'] }>({ meteo: [], alertes: [] });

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
    this.chargementCarte.set(true);
    this.vergers.set([]);
    this.chargerPageVergers(0, []);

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

  private chargerPageVergers(page: number, accumulated: VergerCarteResponse[]): void {
    this.vergerService.listerVergersPourCarte(page).subscribe({
      next: (batch) => {
        const all = [...accumulated, ...batch];
        this.vergers.set(all);
        if (batch.length === 500) {
          this.chargerPageVergers(page + 1, all);
          return;
        }
        this.chargementCarte.set(false);
        this.renderMarkers();
      },
      error: (err) => {
        this.chargementCarte.set(false);
        this.errorMessage.set(err?.error?.message || 'Impossible de charger les vergers.');
        this.renderMarkers();
      },
    });
  }

  chargerEnvirons(): void {
    const centre = this.map?.getCenter();
    if (!centre) return;
    const rayon = Math.min(100, Math.max(1, Number(this.rayonKm()) || 10));
    this.rayonKm.set(rayon);
    this.vergerService.listerEnvirons(centre.lat, centre.lng, rayon).subscribe({
      next: (data) => this.environs.set(data),
      error: (err) => this.errorMessage.set(err?.error?.message || 'Impossible de charger la météo et les alertes proches.'),
    });
  }

  focusVerger(v: VergerCarteResponse): void {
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

      const color = this.colorForMaturite(v.niveauMaturite);
      const varietesHtml = v.varietes.map((variete) => `<li>${variete}</li>`).join('');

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
          (varietesHtml ? `<br/>Variétés : <ul>${varietesHtml}</ul>` : '')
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

  private colorForMaturite(niveau?: number): string {
    if (niveau === undefined || !Number.isFinite(niveau)) return '#64748b';
    const value = Math.max(0, Math.min(100, niveau)) / 100;
    const red = Math.round(180 + 54 * value);
    const green = Math.round(190 - 110 * value);
    const blue = Math.round(90 - 65 * value);
    return `rgb(${red}, ${green}, ${blue})`;
  }
}
