import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import {
  FormArray,
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import {
  StatutVerger,
  VarieteResponse,
  VergerResponse,
  VergerSaveRequest,
} from '../../../core/models/verger.model';
import { VergerService } from '../../../core/services/verger.service';

export type VergerFilter = 'ALL' | 'ACTIF' | 'ANNULE';

@Component({
  selector: 'app-gestion-vergers',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './gestion-vergers.component.html',
  styleUrl: './gestion-vergers.component.scss',
})
export class GestionVergersComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly vergerService = inject(VergerService);

  readonly vergers = signal<VergerResponse[]>([]);
  readonly varietes = signal<VarieteResponse[]>([]);
  readonly filter = signal<VergerFilter>('ACTIF');
  readonly editingId = signal<string | null>(null);
  readonly loading = signal(false);
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);
  readonly confirmingCancelId = signal<string | null>(null);

  readonly statutsInitiaux: { value: StatutVerger; label: string }[] = [
    { value: 'NON_MUR', label: 'Non mur' },
    { value: 'MATURE', label: 'Mature' },
    { value: 'EN_RECOLTE', label: 'En recolte' },
    { value: 'RECOLTE', label: 'Recolte' },
  ];

  readonly filteredVergers = computed(() => {
    const mode = this.filter();
    const list = this.vergers();
    if (mode === 'ACTIF') {
      return list.filter((v) => v.actif);
    }
    if (mode === 'ANNULE') {
      return list.filter((v) => !v.actif);
    }
    return list;
  });

  readonly form = this.fb.nonNullable.group({
    code: ['', [Validators.required]],
    nom: ['', [Validators.required]],
    longitude: [10.76, [Validators.required, Validators.min(-180), Validators.max(180)]],
    latitude: [34.74, [Validators.required, Validators.min(-90), Validators.max(90)]],
    statutInitial: ['NON_MUR' as StatutVerger],
    campagne: [this.defaultCampagne(), [Validators.pattern(/^[0-9]{4}-[0-9]{4}$/)]],
    rendementEstime: [null as number | null, [Validators.min(0)]],
    parcelles: this.fb.array<FormGroup>([this.createParcelleGroup()]),
  });

  ngOnInit(): void {
    this.chargerDonnees();
  }

  get parcellesArray(): FormArray<FormGroup> {
    return this.form.controls.parcelles;
  }

  get totalSuperficie(): number {
    const total = this.parcellesArray.controls.reduce((sum, ctrl) => {
      const val = Number(ctrl.get('superficie')?.value) || 0;
      return sum + (val > 0 ? val : 0);
    }, 0);
    return Math.round(total * 10000) / 10000;
  }

  get totalArbres(): number {
    return this.parcellesArray.controls.reduce((sum, ctrl) => {
      const val = Number(ctrl.get('nbArbres')?.value) || 0;
      return sum + (val > 0 ? Math.floor(val) : 0);
    }, 0);
  }

  chargerDonnees(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.vergerService.listerMesVergers().subscribe({
      next: (list) => {
        this.vergers.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message || 'Impossible de charger vos vergers. Verifiez votre connexion.'
        );
      },
    });

    this.vergerService.listerVarietes().subscribe({
      next: (list) => this.varietes.set(list),
      error: (err) => {
        this.errorMessage.set(
          err?.error?.message || 'Impossible de charger la liste des varietes.'
        );
      },
    });
  }

  setFilter(mode: VergerFilter): void {
    this.filter.set(mode);
  }

  ajouterParcelle(): void {
    if (this.parcellesArray.length >= 50) {
      return;
    }
    this.parcellesArray.push(this.createParcelleGroup());
  }

  supprimerParcelle(index: number): void {
    if (this.parcellesArray.length <= 1) {
      return;
    }
    this.parcellesArray.removeAt(index);
  }

  utiliserPositionGps(): void {
    if (!navigator.geolocation) {
      this.errorMessage.set('La geolocalisation nest pas supportee par ce navigateur.');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        this.form.patchValue({
          longitude: Number(pos.coords.longitude.toFixed(6)),
          latitude: Number(pos.coords.latitude.toFixed(6)),
        });
      },
      () => {
        this.errorMessage.set('Impossible de recuperer votre position GPS.');
      }
    );
  }

  editerVerger(verger: VergerResponse): void {
    if (!verger.actif) {
      return;
    }
    this.editingId.set(verger.id);
    this.successMessage.set(null);
    this.errorMessage.set(null);

    this.parcellesArray.clear();
    for (const p of verger.parcelles) {
      const resolvedVarieteId = this.resolveVarieteId(p.variete);
      this.parcellesArray.push(
        this.createParcelleGroup({
          code: p.code,
          superficie: p.superficie,
          nbArbres: p.nbArbres,
          varieteId: resolvedVarieteId,
        })
      );
    }
    if (this.parcellesArray.length === 0) {
      this.parcellesArray.push(this.createParcelleGroup());
    }

    this.form.patchValue({
      code: verger.code,
      nom: verger.nom,
      longitude: verger.localisation?.longitude ?? 10.76,
      latitude: verger.localisation?.latitude ?? 34.74,
      statutInitial: verger.statut?.valeur ?? 'NON_MUR',
      campagne: verger.statut?.campagne ?? this.defaultCampagne(),
      rendementEstime: verger.rendementEstime ?? null,
    });
    this.form.markAsPristine();
    this.form.markAsUntouched();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  reinitialiserFormulaire(): void {
    this.editingId.set(null);
    this.parcellesArray.clear();
    this.parcellesArray.push(this.createParcelleGroup());
    this.form.reset({
      code: '',
      nom: '',
      longitude: 10.76,
      latitude: 34.74,
      statutInitial: 'NON_MUR',
      campagne: this.defaultCampagne(),
      rendementEstime: null,
    });
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.errorMessage.set('Veuillez verifier les champs obligatoires du formulaire (code, nom, parcelles, variete).');
      return;
    }

    const raw = this.form.getRawValue();
    const payload: VergerSaveRequest = {
      code: raw.code.trim(),
      nom: raw.nom.trim(),
      localisation: {
        longitude: Number(raw.longitude),
        latitude: Number(raw.latitude),
      },
      parcelles: raw.parcelles.map((p) => ({
        code: String(p['code']).trim(),
        superficie: Number(p['superficie']),
        nbArbres: Number(p['nbArbres']),
        varieteId: String(p['varieteId']),
      })),
      statutInitial: raw.statutInitial,
      campagne: raw.campagne.trim() || undefined,
      rendementEstime: raw.rendementEstime !== null ? Number(raw.rendementEstime) : undefined,
    };

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    const currentEditId = this.editingId();
    const request$ = currentEditId
      ? this.vergerService.modifierVerger(currentEditId, payload)
      : this.vergerService.creerVerger(payload);

    request$.subscribe({
      next: (saved) => {
        this.submitting.set(false);
        if (currentEditId) {
          this.vergers.update((list) => list.map((v) => (v.id === saved.id ? saved : v)));
          this.successMessage.set(`Verger ${saved.code} mis a jour.`);
        } else {
          this.vergers.update((list) => [saved, ...list]);
          this.successMessage.set(`Verger ${saved.code} cree avec succes.`);
        }
        this.reinitialiserFormulaire();
      },
      error: (err) => {
        this.submitting.set(false);
        this.errorMessage.set(
          err?.error?.message || 'Erreur lors de lenregistrement du verger.'
        );
      },
    });
  }

  demanderConfirmationAnnulation(id: string): void {
    this.confirmingCancelId.set(id);
  }

  annulerConfirmation(): void {
    this.confirmingCancelId.set(null);
  }

  confirmerAnnulation(id: string): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.vergerService.annulerVerger(id).subscribe({
      next: (updated) => {
        this.confirmingCancelId.set(null);
        this.vergers.update((list) => list.map((v) => (v.id === updated.id ? updated : v)));
        if (this.editingId() === updated.id) {
          this.reinitialiserFormulaire();
        }
        this.successMessage.set(`Verger ${updated.code} annule.`);
      },
      error: (err) => {
        this.confirmingCancelId.set(null);
        this.errorMessage.set(err?.error?.message || 'Impossible dannuler ce verger.');
      },
    });
  }

  private createParcelleGroup(initial?: {
    code?: string;
    superficie?: number;
    nbArbres?: number;
    varieteId?: string;
  }): FormGroup {
    return this.fb.nonNullable.group({
      code: [initial?.code ?? '', Validators.required],
      superficie: [initial?.superficie ?? 1, [Validators.required, Validators.min(0.01)]],
      nbArbres: [initial?.nbArbres ?? 50, [Validators.required, Validators.min(0)]],
      varieteId: [initial?.varieteId ?? '', Validators.required],
    });
  }

  private resolveVarieteId(variete?: { id?: string; code?: string; nom?: string }): string {
    if (!variete) {
      return '';
    }
    const list = this.varietes();
    if (variete.id && list.some((v) => v.id === variete.id)) {
      return variete.id;
    }
    const byCodeOrName = list.find(
      (v) =>
        (variete.code && v.code.toLowerCase() === variete.code.toLowerCase()) ||
        (variete.nom && v.nom.toLowerCase() === variete.nom.toLowerCase())
    );
    return byCodeOrName?.id ?? '';
  }

  private defaultCampagne(): string {
    const now = new Date();
    const startYear = now.getMonth() >= 8 ? now.getFullYear() : now.getFullYear() - 1;
    return `${startYear}-${startYear + 1}`;
  }
}
