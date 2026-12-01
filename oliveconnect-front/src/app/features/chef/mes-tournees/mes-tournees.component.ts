import { CommonModule } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CollecteResponse, SaisieRequest } from '../../../core/models/collecte.model';
import { TourneeResponse } from '../../../core/models/tournee.model';
import { StatutVerger } from '../../../core/models/verger.model';
import { CollecteService } from '../../../core/services/collecte.service';
import { DevAuthService } from '../../../core/services/dev-auth.service';
import { TourneeService } from '../../../core/services/tournee.service';

interface SaisieDraft {
  quantite: number | null;
  statutVerger: StatutVerger;
  commentaire: string;
  terminerCollecte: boolean;
}

@Component({
  selector: 'app-mes-tournees',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './mes-tournees.component.html',
  styleUrl: './mes-tournees.component.scss',
})
export class MesTourneesComponent {
  private readonly tourneeService = inject(TourneeService);
  private readonly collecteService = inject(CollecteService);
  private readonly devAuth = inject(DevAuthService);

  readonly tournees = signal<TourneeResponse[]>([]);
  readonly aujourdhuiSeulement = signal(true);
  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);
  readonly activeCollecteId = signal<string | null>(null);
  readonly drafts = signal<Record<string, SaisieDraft>>({});

  readonly statutsVerger: { value: StatutVerger; label: string }[] = [
    { value: 'EN_RECOLTE', label: 'En recolte' },
    { value: 'RECOLTE', label: 'Recolte' },
    { value: 'MATURE', label: 'Mature' },
    { value: 'NON_MUR', label: 'Non mur' },
  ];

  constructor() {
    effect(() => {
      this.devAuth.sessionVersion();
      this.chargerTournees();
    });
  }

  setModeJour(aujourdhui: boolean): void {
    this.aujourdhuiSeulement.set(aujourdhui);
    this.chargerTournees();
  }

  chargerTournees(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.tourneeService.listerMesTournees(this.aujourdhuiSeulement()).subscribe({
      next: (list) => {
        this.tournees.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message || "Acces reserve au Chef d'equipe. Verifiez votre compte."
        );
      },
    });
  }

  demarrer(tournee: TourneeResponse): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.tourneeService.demarrerTournee(tournee.id).subscribe({
      next: (updated) => {
        this.tournees.update((list) => list.map((t) => (t.id === updated.id ? updated : t)));
        this.successMessage.set(`Tournee ${updated.code} demarree.`);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Impossible de demarrer cette tournee.');
      },
    });
  }

  terminer(tournee: TourneeResponse): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.tourneeService.terminerTournee(tournee.id).subscribe({
      next: (updated) => {
        this.tournees.update((list) => list.map((t) => (t.id === updated.id ? updated : t)));
        this.successMessage.set(`Tournee ${updated.code} terminee.`);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Impossible de terminer cette tournee.');
      },
    });
  }

  ouvrirSaisie(collecte: CollecteResponse): void {
    this.activeCollecteId.set(collecte.id);
    this.drafts.update((map) => ({
      ...map,
      [collecte.id]: map[collecte.id] ?? {
        quantite: collecte.quantiteEstimee ?? 0,
        statutVerger: 'EN_RECOLTE',
        commentaire: '',
        terminerCollecte: true,
      },
    }));
  }

  fermerSaisie(): void {
    this.activeCollecteId.set(null);
  }

  getDraft(collecteId: string): SaisieDraft {
    return (
      this.drafts()[collecteId] ?? {
        quantite: 0,
        statutVerger: 'EN_RECOLTE',
        commentaire: '',
        terminerCollecte: true,
      }
    );
  }

  enregistrerSaisie(tourneeId: string, collecte: CollecteResponse): void {
    const draft = this.getDraft(collecte.id);
    if (draft.quantite === null || draft.quantite < 0) {
      this.errorMessage.set('La quantite recoltee doit etre positive ou nulle.');
      return;
    }

    const payload: SaisieRequest = {
      quantite: Number(draft.quantite),
      statutVerger: draft.statutVerger,
      commentaire: draft.commentaire.trim() || undefined,
      terminerCollecte: draft.terminerCollecte,
    };

    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.collecteService.ajouterSaisie(collecte.id, payload).subscribe({
      next: (updatedCollecte) => {
        this.activeCollecteId.set(null);
        this.tournees.update((list) =>
          list.map((t) =>
            t.id === tourneeId
              ? {
                  ...t,
                  collectes: t.collectes.map((c) =>
                    c.id === updatedCollecte.id ? updatedCollecte : c
                  ),
                }
              : t
          )
        );
        this.successMessage.set(
          `Saisie enregistree pour ${updatedCollecte.verger.code} (${updatedCollecte.quantiteRecoltee ?? 0} kg).`
        );
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || "Erreur lors de l'enregistrement de la saisie.");
      },
    });
  }
}
