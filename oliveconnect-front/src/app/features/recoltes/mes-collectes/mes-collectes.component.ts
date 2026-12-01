import { CommonModule } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CollecteResponse } from '../../../core/models/collecte.model';
import {
  DemandeRecolteResponse,
  TypeRecolte,
} from '../../../core/models/demande-recolte.model';
import { CollecteService } from '../../../core/services/collecte.service';
import { DemandeRecolteService } from '../../../core/services/demande-recolte.service';
import { DevAuthService } from '../../../core/services/dev-auth.service';

@Component({
  selector: 'app-mes-collectes',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './mes-collectes.component.html',
  styleUrl: './mes-collectes.component.scss',
})
export class MesCollectesComponent {
  private readonly collecteService = inject(CollecteService);
  private readonly demandeService = inject(DemandeRecolteService);
  private readonly devAuth = inject(DevAuthService);

  readonly todayIso = new Date().toISOString().slice(0, 10);

  readonly collectes = signal<CollecteResponse[]>([]);
  readonly demandes = signal<DemandeRecolteResponse[]>([]);
  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly editingCollecteId = signal<string | null>(null);
  readonly collecteDatePrevue = signal('');
  readonly collecteQuantite = signal<number | null>(null);

  readonly editingDemandeId = signal<string | null>(null);
  readonly demandeType = signal<TypeRecolte>('PLANIFIEE');
  readonly demandeDateSouhaitee = signal('');
  readonly demandeQuantite = signal<number | null>(null);
  readonly demandeRemarque = signal('');

  constructor() {
    effect(() => {
      this.devAuth.sessionVersion();
      this.chargerDonnees();
    });
  }

  chargerDonnees(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.collecteService.listerMesCollectes().subscribe({
      next: (list) => {
        this.collectes.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message || 'Impossible de charger vos collectes. Verifiez votre connexion.'
        );
      },
    });

    this.demandeService.listerMesDemandes().subscribe({
      next: (list) => this.demandes.set(list),
      error: () => {},
    });
  }

  ouvrirEditCollecte(c: CollecteResponse): void {
    this.editingCollecteId.set(c.id);
    this.collecteDatePrevue.set(c.datePrevue);
    this.collecteQuantite.set(c.quantiteEstimee ?? null);
  }

  fermerEditCollecte(): void {
    this.editingCollecteId.set(null);
  }

  sauvegarderCollecte(c: CollecteResponse): void {
    if (!this.collecteDatePrevue() || this.collecteDatePrevue() < this.todayIso) {
      this.errorMessage.set('La date prevue ne peut pas etre passee.');
      return;
    }

    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.collecteService
      .modifierCollecte(c.id, {
        datePrevue: this.collecteDatePrevue(),
        quantiteEstimee: this.collecteQuantite() ?? undefined,
      })
      .subscribe({
        next: (updated) => {
          this.editingCollecteId.set(null);
          this.collectes.update((list) => list.map((x) => (x.id === updated.id ? updated : x)));
          this.successMessage.set(`Collecte ${updated.verger.code} mise a jour.`);
        },
        error: (err) => {
          this.errorMessage.set(err?.error?.message || 'Impossible de modifier cette collecte.');
        },
      });
  }

  annulerCollecte(c: CollecteResponse): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.collecteService.annulerCollecte(c.id).subscribe({
      next: (updated) => {
        this.collectes.update((list) => list.map((x) => (x.id === updated.id ? updated : x)));
        this.successMessage.set(`Collecte ${updated.verger.code} annulee.`);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || "Impossible d'annuler cette collecte.");
      },
    });
  }

  ouvrirEditDemande(d: DemandeRecolteResponse): void {
    this.editingDemandeId.set(d.id);
    this.demandeType.set(d.type);
    this.demandeDateSouhaitee.set(d.dateSouhaitee);
    this.demandeQuantite.set(d.quantiteEstimee ?? null);
    this.demandeRemarque.set(d.remarque ?? '');
  }

  fermerEditDemande(): void {
    this.editingDemandeId.set(null);
  }

  sauvegarderDemande(d: DemandeRecolteResponse): void {
    if (!this.demandeDateSouhaitee() || this.demandeDateSouhaitee() < this.todayIso) {
      this.errorMessage.set('La date souhaitee ne peut pas etre passee.');
      return;
    }

    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.demandeService
      .modifierDemande(d.id, {
        type: this.demandeType(),
        dateSouhaitee: this.demandeDateSouhaitee(),
        quantiteEstimee: this.demandeQuantite() ?? undefined,
        remarque: this.demandeRemarque().trim() || undefined,
      })
      .subscribe({
        next: (updated) => {
          this.editingDemandeId.set(null);
          this.demandes.update((list) => list.map((x) => (x.id === updated.id ? updated : x)));
          this.successMessage.set(`Demande ${updated.numeroSuivi} mise a jour.`);
        },
        error: (err) => {
          this.errorMessage.set(err?.error?.message || 'Impossible de modifier cette demande.');
        },
      });
  }

  annulerDemande(d: DemandeRecolteResponse): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.demandeService.annulerDemande(d.id).subscribe({
      next: (updated) => {
        this.demandes.update((list) => list.map((x) => (x.id === updated.id ? updated : x)));
        this.successMessage.set(`Demande ${updated.numeroSuivi} annulee.`);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || "Impossible d'annuler cette demande.");
      },
    });
  }
}
