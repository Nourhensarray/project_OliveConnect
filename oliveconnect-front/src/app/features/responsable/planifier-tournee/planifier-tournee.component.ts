import { CommonModule } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CollecteResponse } from '../../../core/models/collecte.model';
import {
  ChefEquipeOption,
  PressoirResponse,
  RessourceResponse,
  TourneeCreateRequest,
  TourneeResponse,
} from '../../../core/models/tournee.model';
import { CollecteService } from '../../../core/services/collecte.service';
import { DevAuthService } from '../../../core/services/dev-auth.service';
import { TourneeService } from '../../../core/services/tournee.service';

@Component({
  selector: 'app-planifier-tournee',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './planifier-tournee.component.html',
  styleUrl: './planifier-tournee.component.scss',
})
export class PlanifierTourneeComponent {
  private readonly fb = inject(FormBuilder);
  private readonly tourneeService = inject(TourneeService);
  private readonly collecteService = inject(CollecteService);
  private readonly devAuth = inject(DevAuthService);

  readonly collectesDisponibles = signal<CollecteResponse[]>([]);
  readonly tournees = signal<TourneeResponse[]>([]);
  readonly chefs = signal<ChefEquipeOption[]>([]);
  readonly pressoirs = signal<PressoirResponse[]>([]);
  readonly ressources = signal<RessourceResponse[]>([]);

  readonly selectedCollecteIds = signal<string[]>([]);
  readonly selectedRessourceIds = signal<string[]>([]);

  readonly loading = signal(false);
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    code: [''],
    heureDebut: [this.defaultDateTime(8, 0), Validators.required],
    heureFin: [this.defaultDateTime(17, 0), Validators.required],
    chefEquipeId: ['', Validators.required],
    pressoirId: ['', Validators.required],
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

    this.collecteService.listerCollectes('A_PLANIFIER').subscribe({
      next: (list) => {
        this.collectesDisponibles.set(list);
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

    this.tourneeService.listerTournees().subscribe({
      next: (list) => this.tournees.set(list),
      error: () => {},
    });

    this.tourneeService.listerChefsEquipe().subscribe({
      next: (list) => this.chefs.set(list),
      error: () => {},
    });

    this.tourneeService.listerPressoirs().subscribe({
      next: (list) => this.pressoirs.set(list),
      error: () => {},
    });

    this.tourneeService.listerRessourcesDisponibles().subscribe({
      next: (list) => this.ressources.set(list),
      error: () => {},
    });
  }

  toggleCollecte(id: string): void {
    this.selectedCollecteIds.update((prev) =>
      prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]
    );
  }

  toggleRessource(id: string): void {
    this.selectedRessourceIds.update((prev) =>
      prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]
    );
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    if (this.selectedCollecteIds().length === 0) {
      this.errorMessage.set('Selectionnez au moins une collecte a planifier.');
      return;
    }

    const raw = this.form.getRawValue();
    const debutIso = new Date(raw.heureDebut).toISOString();
    const finIso = new Date(raw.heureFin).toISOString();

    if (debutIso >= finIso) {
      this.errorMessage.set("L'heure de debut doit etre anterieure a l'heure de fin.");
      return;
    }

    const payload: TourneeCreateRequest = {
      code: raw.code.trim() || undefined,
      heureDebut: debutIso,
      heureFin: finIso,
      chefEquipeId: raw.chefEquipeId,
      pressoirId: raw.pressoirId,
      collecteIds: this.selectedCollecteIds(),
      affectations: this.selectedRessourceIds().map((ressourceId) => ({
        ressourceId,
        quantite: 1,
      })),
    };

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.tourneeService.planifierTournee(payload).subscribe({
      next: (created) => {
        this.submitting.set(false);
        this.successMessage.set(`Tournee ${created.code} planifiee avec succes.`);
        this.tournees.update((prev) => [created, ...prev]);
        const plannedIds = new Set(this.selectedCollecteIds());
        this.collectesDisponibles.update((prev) => prev.filter((c) => !plannedIds.has(c.id)));
        this.selectedCollecteIds.set([]);
        this.selectedRessourceIds.set([]);
        this.form.patchValue({ code: '' });
      },
      error: (err) => {
        this.submitting.set(false);
        this.errorMessage.set(
          err?.error?.message || 'Erreur lors de la planification de la tournee.'
        );
      },
    });
  }

  annulerTournee(id: string): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.tourneeService.annulerTournee(id).subscribe({
      next: (updated) => {
        this.tournees.update((prev) => prev.map((t) => (t.id === updated.id ? updated : t)));
        this.successMessage.set(`Tournee ${updated.code} annulee.`);
        this.collecteService.listerCollectes('A_PLANIFIER').subscribe({
          next: (list) => this.collectesDisponibles.set(list),
          error: () => {},
        });
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || "Impossible d'annuler cette tournee.");
      },
    });
  }

  private defaultDateTime(hour: number, minute: number): string {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    d.setHours(hour, minute, 0, 0);
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(hour)}:${pad(minute)}`;
  }
}
