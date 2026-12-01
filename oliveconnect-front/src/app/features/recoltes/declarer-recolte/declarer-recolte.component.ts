import { CommonModule } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  DemandeRecolteCreateRequest,
  DemandeRecolteResponse,
  TypeRecolte,
  VergerOption,
} from '../../../core/models/demande-recolte.model';
import { DemandeRecolteService } from '../../../core/services/demande-recolte.service';
import { DevAuthService } from '../../../core/services/dev-auth.service';

@Component({
  selector: 'app-declarer-recolte',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './declarer-recolte.component.html',
  styleUrl: './declarer-recolte.component.scss',
})
export class DeclarerRecolteComponent {
  private readonly fb = inject(FormBuilder);
  private readonly demandeService = inject(DemandeRecolteService);
  private readonly devAuth = inject(DevAuthService);

  readonly todayIso = new Date().toISOString().slice(0, 10);

  readonly vergers = signal<VergerOption[]>([]);
  readonly mesDemandes = signal<DemandeRecolteResponse[]>([]);
  readonly loadingVergers = signal(false);
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly createdDemande = signal<DemandeRecolteResponse | null>(null);

  readonly form = this.fb.nonNullable.group({
    vergerId: ['', Validators.required],
    type: ['PLANIFIEE' as TypeRecolte, Validators.required],
    dateSouhaitee: [this.todayIso, Validators.required],
    quantiteEstimee: [null as number | null, [Validators.min(0)]],
    photoUrl: [''],
    remarque: ['', [Validators.maxLength(1000)]],
  });

  constructor() {
    effect(() => {
      this.devAuth.sessionVersion();
      this.chargerDonnees();
    });
  }

  chargerDonnees(): void {
    this.loadingVergers.set(true);
    this.errorMessage.set(null);
    this.demandeService.listerMesVergersActifs().subscribe({
      next: (list) => {
        this.vergers.set(list);
        if (list.length === 1 && !this.form.controls.vergerId.value) {
          this.form.controls.vergerId.setValue(list[0].id);
        }
        this.loadingVergers.set(false);
      },
      error: (err) => {
        this.loadingVergers.set(false);
        this.errorMessage.set(
          err?.error?.message || 'Impossible de charger vos vergers actifs. Verifiez votre connexion.'
        );
      },
    });

    this.demandeService.listerMesDemandes().subscribe({
      next: (demandes) => this.mesDemandes.set(demandes),
      error: () => {},
    });
  }

  selectType(type: TypeRecolte): void {
    this.form.controls.type.setValue(type);
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    if (raw.dateSouhaitee < this.todayIso) {
      this.errorMessage.set('La date souhaitee ne peut pas etre passee.');
      return;
    }

    const payload: DemandeRecolteCreateRequest = {
      vergerId: raw.vergerId,
      type: raw.type,
      dateSouhaitee: raw.dateSouhaitee,
      quantiteEstimee: raw.quantiteEstimee ?? undefined,
      photoUrl: raw.photoUrl.trim() || undefined,
      remarque: raw.remarque.trim() || undefined,
    };

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.createdDemande.set(null);

    this.demandeService.declarerRecolte(payload).subscribe({
      next: (created) => {
        this.submitting.set(false);
        this.createdDemande.set(created);
        this.mesDemandes.update((prev) => [created, ...prev]);
        this.form.patchValue({
          quantiteEstimee: null,
          photoUrl: '',
          remarque: '',
        });
      },
      error: (err) => {
        this.submitting.set(false);
        this.errorMessage.set(
          err?.error?.message || 'Erreur lors de la declaration de la recolte.'
        );
      },
    });
  }
}
