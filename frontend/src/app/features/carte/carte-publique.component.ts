import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, ElementRef, inject, input, OnDestroy, signal, ViewChild } from '@angular/core';
import * as L from 'leaflet';
import { VergerService } from '../../core/services/verger.service';

@Component({
  selector: 'app-carte-publique',
  standalone: true,
  imports: [CommonModule],
  template: `
    <section class="public-map-page" [class.public-map-embedded]="embedded()" [class.public-map-preview]="preview()">
      @if (!embedded()) {
        <h1>Carte publique des vergers</h1>
        <p>La carte présente le statut, les variétés et la maturité des vergers sans afficher d’informations personnelles.</p>
      }
      @if (!preview()) { <section class="filters">
        <label>Statut
          <select [value]="statut()" (change)="statut.set($any($event.target).value)">
            <option value="">Tous</option><option value="NON_MUR">Non mûr</option>
            <option value="MATURE">Mature</option><option value="EN_RECOLTE">En récolte</option>
            <option value="RECOLTE">Récolté</option>
          </select>
        </label>
        <label>Variété <input [value]="variete()" (input)="variete.set($any($event.target).value)" placeholder="Nom de variété" /></label>
        <button type="button" (click)="charger()">Appliquer</button>
      </section> }
      @if (erreur()) { <p role="alert">{{ erreur() }}</p> }
      <div #mapContainer class="public-map"></div>
    </section>
  `,
  styles: [`
    :host{display:block;color:#1f2a1c;font-family:system-ui,sans-serif}.public-map-page{max-width:1200px;margin:2rem auto;padding:0 1rem}.public-map-embedded{max-width:none;margin:0;padding:0}.public-map-preview .public-map{height:380px;min-height:300px}
    .filters{display:flex;flex-wrap:wrap;align-items:end;gap:1rem;background:white;border:1px solid #dce4d0;border-radius:14px;padding:1rem;margin:1rem 0}
    label{display:grid;gap:.35rem}input,select{min-width:10rem;padding:.55rem;border:1px solid #cbd5c0;border-radius:8px}
    button{padding:.6rem 1rem;background:#315a33;color:white;border:0;border-radius:8px;cursor:pointer}
    .public-map{height:min(70vh,650px);min-height:380px;border-radius:14px;border:1px solid #dce4d0}
  `],
})
export class CartePubliqueComponent implements AfterViewInit, OnDestroy {
  readonly embedded = input(false);
  readonly preview = input(false);
  @ViewChild('mapContainer', { static: true }) mapContainer!: ElementRef<HTMLDivElement>;
  private readonly vergerService = inject(VergerService);
  private map?: L.Map;
  private markers?: L.LayerGroup;
  readonly statut = signal('');
  readonly variete = signal('');
  readonly erreur = signal<string | null>(null);

  ngAfterViewInit(): void {
    this.map = L.map(this.mapContainer.nativeElement, { center: [34.74, 10.76], zoom: 8 });
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap', maxZoom: 18,
    }).addTo(this.map);
    this.markers = L.layerGroup().addTo(this.map);
    this.charger();
  }

  charger(): void {
    this.erreur.set(null);
    this.vergerService.listerPositionsCartePublique(this.statut(), this.variete()).subscribe({
      next: (positions) => {
        if (!this.map || !this.markers) return;
        this.markers.clearLayers();
        const points: L.LatLngExpression[] = [];
        for (const p of positions) {
          const point: L.LatLngExpression = [p.localisation.latitude, p.localisation.longitude];
          points.push(point);
          const details = [p.statut ? `Statut : ${p.statut}` : '', p.varietes.length ? `Variétés : ${p.varietes.join(', ')}` : '', p.niveauMaturite != null ? `Maturité : ${p.niveauMaturite}/100` : ''].filter(Boolean).join(' · ');
          const popup = document.createElement('div');
          popup.textContent = details || 'Verger oléicole';
          L.circleMarker(point, { radius: 7, color: '#315a33', fillColor: '#5b8e4a', fillOpacity: .85 })
            .bindPopup(popup)
            .addTo(this.markers);
        }
        if (points.length) this.map.fitBounds(L.latLngBounds(points), { padding: [24, 24], maxZoom: 12 });
      },
      error: () => this.erreur.set('La carte publique est temporairement indisponible.'),
    });
  }

  ngOnDestroy(): void { this.map?.remove(); }
}
