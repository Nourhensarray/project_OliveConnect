import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import {
  DemandeInscription,
  StatutInscription,
} from '../../core/models/inscription.model';
import { InscriptionService } from '../../core/services/inscription.service';

@Component({
  selector: 'app-inscriptions',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './inscriptions.component.html',
  styleUrl: './inscriptions.component.scss',
})
export class InscriptionsComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly inscriptionService = inject(InscriptionService);

  readonly demandes = signal<DemandeInscription[]>([]);
  readonly statutFiltre = signal<StatutInscription | ''>('EN_ATTENTE');
  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);
  readonly demandeEnTraitement = signal<DemandeInscription | null>(null);
  readonly action = signal<'valider' | 'refuser' | null>(null);

  readonly enAttente = computed(() =>
    this.demandes().filter((demande) => demande.statut === 'EN_ATTENTE').length,
  );

  readonly validationForm = this.fb.nonNullable.group({
    motDePasseInitial: ['', [Validators.required, Validators.minLength(8)]],
  });

  readonly refusForm = this.fb.nonNullable.group({
    motifRefus: ['', [Validators.required, Validators.maxLength(500)]],
  });

  ngOnInit(): void {
    this.chargerDemandes();
  }

  chargerDemandes(): void {
    this.loading.set(true);
    this.errorMessage.set(null);
    const statut = this.statutFiltre();
    this.inscriptionService.lister(statut || undefined).subscribe({
      next: (demandes) => {
        this.demandes.set(demandes);
        this.loading.set(false);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message ?? 'Impossible de charger les demandes.');
        this.loading.set(false);
      },
    });
  }

  filtrer(statut: StatutInscription | ''): void {
    this.statutFiltre.set(statut);
    this.chargerDemandes();
  }

  ouvrirValidation(demande: DemandeInscription): void {
    this.demandeEnTraitement.set(demande);
    this.action.set('valider');
    this.errorMessage.set(null);
    this.validationForm.reset({ motDePasseInitial: '' });
  }

  ouvrirRefus(demande: DemandeInscription): void {
    this.demandeEnTraitement.set(demande);
    this.action.set('refuser');
    this.errorMessage.set(null);
    this.refusForm.reset({ motifRefus: '' });
  }

  fermerModal(): void {
    this.action.set(null);
    this.demandeEnTraitement.set(null);
  }

  valider(): void {
    const demande = this.demandeEnTraitement();
    if (!demande || this.validationForm.invalid) {
      this.validationForm.markAllAsTouched();
      return;
    }
    this.inscriptionService.valider(demande.id, this.validationForm.getRawValue()).subscribe({
      next: () => {
        this.successMessage.set(`Le compte agriculteur de ${demande.prenom} ${demande.nom} a été créé.`);
        this.fermerModal();
        this.chargerDemandes();
      },
      error: (err) => this.errorMessage.set(err?.error?.message ?? 'La validation a échoué.'),
    });
  }

  refuser(): void {
    const demande = this.demandeEnTraitement();
    if (!demande || this.refusForm.invalid) {
      this.refusForm.markAllAsTouched();
      return;
    }
    this.inscriptionService.refuser(demande.id, this.refusForm.getRawValue()).subscribe({
      next: () => {
        this.successMessage.set(`La demande de ${demande.prenom} ${demande.nom} a été refusée.`);
        this.fermerModal();
        this.chargerDemandes();
      },
      error: (err) => this.errorMessage.set(err?.error?.message ?? 'Le refus a échoué.'),
    });
  }

  formatDate(date: string): string {
    return new Intl.DateTimeFormat('fr-TN', { dateStyle: 'medium', timeStyle: 'short' })
      .format(new Date(date));
  }
}
