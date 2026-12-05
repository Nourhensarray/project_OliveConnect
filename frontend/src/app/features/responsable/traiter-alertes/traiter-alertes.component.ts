import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { AlerteResponse, StatutAlerte } from '../../../core/models/alerte.model';
import { AlerteService } from '../../../core/services/alerte.service';

export type AlerteFilter = 'ALL' | StatutAlerte;

@Component({
  selector: 'app-traiter-alertes',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './traiter-alertes.component.html',
  styleUrl: './traiter-alertes.component.scss',
})
export class TraiterAlertesComponent implements OnInit {
  private readonly alerteService = inject(AlerteService);

  readonly alertes = signal<AlerteResponse[]>([]);
  readonly filter = signal<AlerteFilter>('ALL');
  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly filteredAlertes = computed(() => {
    const mode = this.filter();
    const list = this.alertes();
    return mode === 'ALL' ? list : list.filter((a) => a.statut === mode);
  });

  ngOnInit(): void {
    this.chargerAlertes();
  }

  chargerAlertes(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.alerteService.listerAlertes().subscribe({
      next: (list) => {
        this.alertes.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err?.error?.message || 'Impossible de charger les alertes.');
      },
    });
  }

  prendreEnCharge(a: AlerteResponse): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.alerteService.prendreEnCharge(a.id).subscribe({
      next: (updated) => {
        this.alertes.update((list) => list.map((x) => (x.id === updated.id ? updated : x)));
        this.successMessage.set(`Alerte ${updated.type} prise en charge.`);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Action impossible.');
      },
    });
  }

  genererCollecteUrgente(a: AlerteResponse): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.alerteService.genererCollecteUrgente(a.id).subscribe({
      next: () => {
        this.successMessage.set(
          `Collecte urgente generee pour ${a.verger.code} (statut A_PLANIFIER).`
        );
        this.chargerAlertes();
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Impossible de generer la collecte urgente.');
      },
    });
  }

  marquerTraitee(a: AlerteResponse): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.alerteService.marquerTraitee(a.id).subscribe({
      next: (updated) => {
        this.alertes.update((list) => list.map((x) => (x.id === updated.id ? updated : x)));
        this.successMessage.set(`Alerte ${updated.type} marquee comme traitee.`);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Impossible de marquer cette alerte comme traitee.');
      },
    });
  }

  cloturer(a: AlerteResponse): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.alerteService.cloturer(a.id).subscribe({
      next: (updated) => {
        this.alertes.update((list) => list.map((x) => (x.id === updated.id ? updated : x)));
        this.successMessage.set(`Alerte ${updated.type} cloturee.`);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Impossible de cloturer cette alerte.');
      },
    });
  }
}
