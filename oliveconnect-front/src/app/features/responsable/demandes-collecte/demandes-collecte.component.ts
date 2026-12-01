import { CommonModule } from '@angular/common';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CollecteResponse } from '../../../core/models/collecte.model';
import {
  DemandeRecolteResponse,
  StatutDemande,
} from '../../../core/models/demande-recolte.model';
import { CollecteService } from '../../../core/services/collecte.service';
import { DemandeRecolteService } from '../../../core/services/demande-recolte.service';
import { DevAuthService } from '../../../core/services/dev-auth.service';

export type DemandeFilter = 'ALL' | StatutDemande;

@Component({
  selector: 'app-demandes-collecte',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './demandes-collecte.component.html',
  styleUrl: './demandes-collecte.component.scss',
})
export class DemandesCollecteComponent {
  private readonly demandeService = inject(DemandeRecolteService);
  private readonly collecteService = inject(CollecteService);
  private readonly devAuth = inject(DevAuthService);

  readonly demandes = signal<DemandeRecolteResponse[]>([]);
  readonly collectesAPlanifier = signal<CollecteResponse[]>([]);
  readonly filter = signal<DemandeFilter>('SOUMISE');
  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly refusingId = signal<string | null>(null);
  readonly motifRefus = signal('');
  readonly datePrevueMap = signal<Record<string, string>>({});

  readonly filteredDemandes = computed(() => {
    const mode = this.filter();
    const list = this.demandes();
    if (mode === 'ALL') {
      return list;
    }
    return list.filter((d) => d.statut === mode);
  });

  constructor() {
    effect(() => {
      this.devAuth.sessionVersion();
      this.chargerDonnees();
    });
  }

  chargerDonnees(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.demandeService.listerDemandesPourResponsable().subscribe({
      next: (list) => {
        this.demandes.set(list);
        const dates: Record<string, string> = {};
        for (const d of list) {
          dates[d.id] = d.dateSouhaitee;
        }
        this.datePrevueMap.set(dates);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message ||
            'Acces reserve au Responsable de Collecte. Verifiez votre compte.'
        );
      },
    });

    this.collecteService.listerCollectes('A_PLANIFIER').subscribe({
      next: (list) => this.collectesAPlanifier.set(list),
      error: () => {},
    });
  }

  setFilter(mode: DemandeFilter): void {
    this.filter.set(mode);
  }

  updateDatePrevue(id: string, value: string): void {
    this.datePrevueMap.update((map) => ({ ...map, [id]: value }));
  }

  valider(demande: DemandeRecolteResponse): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);
    const datePrevue = this.datePrevueMap()[demande.id] || demande.dateSouhaitee;

    this.demandeService.validerDemande(demande.id, { datePrevue }).subscribe({
      next: (updated) => {
        this.demandes.update((list) => list.map((d) => (d.id === updated.id ? updated : d)));
        this.successMessage.set(
          `Demande ${updated.numeroSuivi} validee. Collecte creee en statut A_PLANIFIER.`
        );
        this.collecteService.listerCollectes('A_PLANIFIER').subscribe({
          next: (list) => this.collectesAPlanifier.set(list),
          error: () => {},
        });
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Impossible de valider cette demande.');
      },
    });
  }

  ouvrirRefus(id: string): void {
    this.refusingId.set(id);
    this.motifRefus.set('');
  }

  annulerRefus(): void {
    this.refusingId.set(null);
    this.motifRefus.set('');
  }

  confirmerRefus(demande: DemandeRecolteResponse): void {
    const motif = this.motifRefus().trim();
    if (!motif) {
      this.errorMessage.set('Veuillez saisir un motif de refus.');
      return;
    }

    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.demandeService.refuserDemande(demande.id, { motifRefus: motif }).subscribe({
      next: (updated) => {
        this.refusingId.set(null);
        this.motifRefus.set('');
        this.demandes.update((list) => list.map((d) => (d.id === updated.id ? updated : d)));
        this.successMessage.set(`Demande ${updated.numeroSuivi} refusee.`);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Impossible de refuser cette demande.');
      },
    });
  }
}
