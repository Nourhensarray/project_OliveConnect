import { CommonModule } from '@angular/common';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  CalendrierSlotResponse,
  DisponibiliteRessourceResponse,
  EtatRessource,
  RessourceResponse,
  RessourceSaveRequest,
  TourneeResponse,
  TypeMateriel,
  TypeRessource,
} from '../../../core/models/tournee.model';
import { DevAuthService } from '../../../core/services/dev-auth.service';
import { RessourceService } from '../../../core/services/ressource.service';
import { TourneeService } from '../../../core/services/tournee.service';

@Component({
  selector: 'app-gestion-ressources',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './gestion-ressources.component.html',
  styleUrl: './gestion-ressources.component.scss',
})
export class GestionRessourcesComponent {
  private readonly fb = inject(FormBuilder);
  private readonly ressourceService = inject(RessourceService);
  private readonly tourneeService = inject(TourneeService);
  private readonly devAuth = inject(DevAuthService);

  readonly ressources = signal<RessourceResponse[]>([]);
  readonly tournees = signal<TourneeResponse[]>([]);
  readonly filterType = signal<'ALL' | TypeRessource>('ALL');
  readonly editingId = signal<string | null>(null);
  readonly loading = signal(false);
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly selectedCalendarRessource = signal<RessourceResponse | null>(null);
  readonly calendrierSlots = signal<CalendrierSlotResponse[]>([]);
  readonly checkDebut = signal(this.defaultDateTime(8, 0));
  readonly checkFin = signal(this.defaultDateTime(17, 0));
  readonly checkQuantite = signal(1);
  readonly disponibiliteResult = signal<DisponibiliteRessourceResponse | null>(null);

  readonly selectedTourneeId = signal('');
  readonly affectRessourceId = signal('');
  readonly affectQuantite = signal(1);

  readonly types: TypeRessource[] = ['OUVRIER', 'TRACTEUR', 'BENNE', 'MATERIEL'];
  readonly etats: EtatRessource[] = ['DISPONIBLE', 'MAINTENANCE', 'HORS_SERVICE'];
  readonly materielTypes: TypeMateriel[] = ['FILET', 'VIBRATEUR'];

  readonly filteredRessources = computed(() => {
    const t = this.filterType();
    const list = this.ressources();
    return t === 'ALL' ? list : list.filter((r) => r.type === t);
  });

  readonly form = this.fb.nonNullable.group({
    type: ['OUVRIER' as TypeRessource, Validators.required],
    code: ['', Validators.required],
    libelle: ['', Validators.required],
    etat: ['DISPONIBLE' as EtatRessource],
    nom: [''],
    prenom: [''],
    telephone: [''],
    specialite: [''],
    immatriculation: [''],
    capaciteTraction: [null as number | null],
    capaciteMax: [4000 as number | null],
    chargeActuelle: [0 as number | null],
    typeMateriel: ['FILET' as TypeMateriel],
    quantiteStock: [10 as number | null],
    seuilApprovisionnement: [2 as number | null],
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

    this.ressourceService.listerRessources().subscribe({
      next: (list) => {
        this.ressources.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message ||
            'Acces reserve au Responsable Logistique ou Collecte. Verifiez votre compte.'
        );
      },
    });

    this.tourneeService.listerTournees().subscribe({
      next: (list) => this.tournees.set(list),
      error: () => {},
    });
  }

  editer(r: RessourceResponse): void {
    if (r.etat === 'HORS_SERVICE') {
      return;
    }
    this.editingId.set(r.id);
    this.form.patchValue({
      type: r.type,
      code: r.code,
      libelle: r.libelle,
      etat: r.etat,
      nom: r.nom ?? '',
      prenom: r.prenom ?? '',
      telephone: r.telephone ?? '',
      specialite: r.specialite ?? '',
      immatriculation: r.immatriculation ?? '',
      capaciteTraction: r.capaciteTraction ?? null,
      capaciteMax: r.capaciteMax ?? 4000,
      chargeActuelle: r.chargeActuelle ?? 0,
      typeMateriel: r.typeMateriel ?? 'FILET',
      quantiteStock: r.quantiteStock ?? 10,
      seuilApprovisionnement: r.seuilApprovisionnement ?? 2,
    });
  }

  reinitialiser(): void {
    this.editingId.set(null);
    this.form.reset({
      type: 'OUVRIER',
      code: '',
      libelle: '',
      etat: 'DISPONIBLE',
      nom: '',
      prenom: '',
      telephone: '',
      specialite: '',
      immatriculation: '',
      capaciteTraction: null,
      capaciteMax: 4000,
      chargeActuelle: 0,
      typeMateriel: 'FILET',
      quantiteStock: 10,
      seuilApprovisionnement: 2,
    });
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const payload: RessourceSaveRequest = {
      type: raw.type,
      code: raw.code.trim(),
      libelle: raw.libelle.trim(),
      etat: raw.etat,
      nom: raw.nom.trim() || undefined,
      prenom: raw.prenom.trim() || undefined,
      telephone: raw.telephone.trim() || undefined,
      specialite: raw.specialite.trim() || undefined,
      immatriculation: raw.immatriculation.trim() || undefined,
      capaciteTraction: raw.capaciteTraction ?? undefined,
      capaciteMax: raw.capaciteMax ?? undefined,
      chargeActuelle: raw.chargeActuelle ?? undefined,
      typeMateriel: raw.typeMateriel,
      quantiteStock: raw.quantiteStock ?? undefined,
      seuilApprovisionnement: raw.seuilApprovisionnement ?? undefined,
    };

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    const id = this.editingId();
    const req$ = id
      ? this.ressourceService.modifierRessource(id, payload)
      : this.ressourceService.creerRessource(payload);

    req$.subscribe({
      next: (saved) => {
        this.submitting.set(false);
        if (id) {
          this.ressources.update((list) => list.map((x) => (x.id === saved.id ? saved : x)));
          this.successMessage.set(`Ressource ${saved.code} mise a jour.`);
        } else {
          this.ressources.update((list) => [saved, ...list]);
          this.successMessage.set(`Ressource ${saved.code} ajoutee.`);
        }
        this.reinitialiser();
      },
      error: (err) => {
        this.submitting.set(false);
        this.errorMessage.set(err?.error?.message || "Erreur lors de l'enregistrement.");
      },
    });
  }

  annuler(r: RessourceResponse): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.ressourceService.annulerRessource(r.id).subscribe({
      next: (updated) => {
        this.ressources.update((list) => list.map((x) => (x.id === updated.id ? updated : x)));
        this.successMessage.set(`Ressource ${updated.code} mise hors service.`);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || "Impossible d'annuler cette ressource.");
      },
    });
  }

  voirCalendrier(r: RessourceResponse): void {
    this.selectedCalendarRessource.set(r);
    this.disponibiliteResult.set(null);
    this.ressourceService.consulterCalendrier(r.id).subscribe({
      next: (slots) => this.calendrierSlots.set(slots),
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Impossible de charger le calendrier.');
      },
    });
  }

  verifierDisponibilite(): void {
    const r = this.selectedCalendarRessource();
    if (!r) {
      return;
    }
    const debutIso = new Date(this.checkDebut()).toISOString();
    const finIso = new Date(this.checkFin()).toISOString();
    this.ressourceService
      .verifierDisponibilite(r.id, debutIso, finIso, this.checkQuantite())
      .subscribe({
        next: (res) => this.disponibiliteResult.set(res),
        error: (err) => {
          this.errorMessage.set(err?.error?.message || 'Erreur lors de la verification.');
        },
      });
  }

  affecterATournee(): void {
    const tourneeId = this.selectedTourneeId();
    const ressourceId = this.affectRessourceId();
    if (!tourneeId || !ressourceId) {
      this.errorMessage.set('Selectionnez une tournee et une ressource.');
      return;
    }

    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.tourneeService
      .ajouterAffectation(tourneeId, {
        ressourceId,
        quantite: Number(this.affectQuantite()) || 1,
      })
      .subscribe({
        next: (updated) => {
          this.tournees.update((list) => list.map((t) => (t.id === updated.id ? updated : t)));
          this.successMessage.set(`Ressource affectee a la tournee ${updated.code}.`);
          const calRes = this.selectedCalendarRessource();
          if (calRes && calRes.id === ressourceId) {
            this.voirCalendrier(calRes);
          }
        },
        error: (err) => {
          this.errorMessage.set(err?.error?.message || "Impossible d'affecter la ressource.");
        },
      });
  }

  retirerAffectation(tourneeId: string, affectationId: string): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.tourneeService.retirerAffectation(tourneeId, affectationId).subscribe({
      next: (updated) => {
        this.tournees.update((list) => list.map((t) => (t.id === updated.id ? updated : t)));
        this.successMessage.set(`Affectation retiree de ${updated.code}.`);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || "Impossible de retirer l'affectation.");
      },
    });
  }

  private defaultDateTime(hour: number, minute: number): string {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(hour)}:${pad(minute)}`;
  }
}
