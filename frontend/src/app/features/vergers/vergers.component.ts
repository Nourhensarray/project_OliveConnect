import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { CreateVergerRequest, User, Verger } from '../../core/models/auth.models';
import { AuthService } from '../../core/services/auth.service';
import { DashboardService } from '../../core/services/dashboard.service';
import { UserService } from '../../core/services/user.service';

@Component({
  selector: 'app-vergers',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './vergers.component.html',
  styleUrl: './vergers.component.scss',
})
export class VergersComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly dashboardService = inject(DashboardService);
  private readonly userService = inject(UserService);
  readonly authService = inject(AuthService);

  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly showModal = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);
  readonly vergers = signal<Verger[]>([]);
  readonly agriculteurs = signal<User[]>([]);

  readonly form = this.fb.nonNullable.group({
    code: ['', [Validators.required]],
    nom: ['', [Validators.required]],
    agriculteurId: [''],
    region: ['', [Validators.required]],
    superficie: [5, [Validators.required, Validators.min(0.1)]],
    nbArbres: [100, [Validators.required, Validators.min(1)]],
    varietePrincipale: ['Chemlali', [Validators.required]],
    statutMaturite: ['NON_MUR', [Validators.required]],
  });

  ngOnInit(): void {
    this.loadVergers();
    if (this.authService.isAdmin()) {
      this.userService.getAll({ role: 'AGRICULTEUR', actif: 'true' }).subscribe({
        next: (list) => this.agriculteurs.set(list),
      });
    }
  }

  loadVergers(): void {
    this.loading.set(true);
    this.dashboardService.getVergers().subscribe({
      next: (list) => {
        this.vergers.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message ?? 'Accès refusé pour consulter les vergers.',
        );
      },
    });
  }

  canCreateVerger(): boolean {
    return (
      this.authService.isAdmin() ||
      this.authService.hasDroit('CONSULTER_SES_VERGERS')
    );
  }

  openModal(): void {
    const firstFarmerId = this.agriculteurs()[0]?.id ?? '';
    this.form.reset({
      code: '',
      nom: '',
      agriculteurId: this.authService.isAdmin() ? firstFarmerId : '',
      region: '',
      superficie: 5,
      nbArbres: 100,
      varietePrincipale: 'Chemlali',
      statutMaturite: 'NON_MUR',
    });
    this.errorMessage.set(null);
    this.showModal.set(true);
  }

  closeModal(): void {
    this.showModal.set(false);
  }

  createVerger(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    const val = this.form.getRawValue();
    const payload: CreateVergerRequest = {
      code: val.code,
      nom: val.nom,
      agriculteurId: this.authService.isAdmin() ? val.agriculteurId : undefined,
      region: val.region,
      superficie: Number(val.superficie),
      nbArbres: Number(val.nbArbres),
      varietePrincipale: val.varietePrincipale,
      statutMaturite: val.statutMaturite,
    };

    this.dashboardService.createVerger(payload).subscribe({
      next: (created) => {
        this.saving.set(false);
        this.showModal.set(false);
        this.successMessage.set(`Verger « ${created.nom} » enregistré dans MongoDB.`);
        this.loadVergers();
      },
      error: (err) => {
        this.saving.set(false);
        this.errorMessage.set(
          err?.error?.message ?? 'Impossible d’enregistrer ce verger.',
        );
      },
    });
  }
}
