import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';

import { Droit, RoleConfig, RoleName } from '../../core/models/auth.models';
import { AuthService } from '../../core/services/auth.service';
import { RoleService } from '../../core/services/role.service';

const PROTECTED_ADMIN_DROITS = new Set([
  'CREER_COMPTE',
  'GERER_COMPTES',
  'GERER_ROLES',
  'CONSULTER_TABLEAU_BORD',
]);
const ROLES_TABLEAU_DE_BORD = new Set<RoleName>([
  'ADMINISTRATEUR',
  'RESPONSABLE_COLLECTE',
  'RESPONSABLE_PRESSOIR',
]);

@Component({
  selector: 'app-roles',
  standalone: true,
  imports: [FormsModule, ReactiveFormsModule],
  templateUrl: './roles.component.html',
  styleUrl: './roles.component.scss',
})
export class RolesComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly roleService = inject(RoleService);
  private readonly authService = inject(AuthService);

  readonly roles = signal<RoleConfig[]>([]);
  readonly droits = signal<Droit[]>([]);
  readonly selectedRoleNom = signal<RoleName>('AGRICULTEUR');
  readonly editLibelle = signal('');
  readonly selectedDroits = signal<Set<string>>(new Set());

  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly showDroitModal = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly droitForm = this.fb.nonNullable.group({
    code: ['', [Validators.required, Validators.pattern(/^[A-Za-z0-9_]+$/)]],
    description: ['', [Validators.required]],
    categorie: ['Personnalisé', [Validators.required]],
  });

  readonly selectedRole = computed(() =>
    this.roles().find((r) => r.nom === this.selectedRoleNom()) ?? null,
  );

  readonly groupedDroits = computed(() => {
    const groups = new Map<string, Droit[]>();
    for (const d of this.droits()) {
      const list = groups.get(d.categorie) ?? [];
      list.push(d);
      groups.set(d.categorie, list);
    }
    return Array.from(groups.entries()).map(([categorie, items]) => ({
      categorie,
      items,
    }));
  });

  ngOnInit(): void {
    this.loadData();
  }

  loadData(keepSelection = false): void {
    forkJoin({
      roles: this.roleService.getAllRoles(),
      droits: this.roleService.getAllDroits(),
    }).subscribe({
      next: ({ roles, droits }) => {
        this.roles.set(roles);
        this.droits.set(droits);
        const target = keepSelection
          ? roles.find((r) => r.nom === this.selectedRoleNom()) ?? roles[0]
          : roles.find((r) => r.nom === 'AGRICULTEUR') ?? roles[0];
        if (target) {
          this.selectRole(target, keepSelection);
        }
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message ?? 'Impossible de charger les rôles et droits depuis la base.',
        );
      },
    });
  }

  selectRole(role: RoleConfig, preserveMessages = false): void {
    this.selectedRoleNom.set(role.nom);
    this.editLibelle.set(role.libelle);
    this.selectedDroits.set(new Set(role.droits));
    if (!preserveMessages) {
      this.successMessage.set(null);
      this.errorMessage.set(null);
    }
  }

  hasSelectedDroit(code: string): boolean {
    return this.selectedDroits().has(code);
  }

  isLockedDroit(code: string): boolean {
    if (this.selectedRoleNom() === 'ADMINISTRATEUR' && PROTECTED_ADMIN_DROITS.has(code)) {
      return true;
    }
    return code === 'CONSULTER_TABLEAU_BORD'
      && !ROLES_TABLEAU_DE_BORD.has(this.selectedRoleNom());
  }

  toggleDroit(code: string): void {
    if (this.isLockedDroit(code)) {
      return;
    }
    const next = new Set(this.selectedDroits());
    if (next.has(code)) {
      next.delete(code);
    } else {
      next.add(code);
    }
    this.selectedDroits.set(next);
  }

  saveRole(): void {
    const role = this.selectedRole();
    if (!role) {
      return;
    }

    this.saving.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.roleService
      .updateRole(role.nom, this.editLibelle(), Array.from(this.selectedDroits()))
      .subscribe({
        next: (updated) => {
          this.saving.set(false);
          this.successMessage.set(
            `Droits enregistrés en base pour le rôle « ${updated.libelle} ».`,
          );
          this.loadData(true);
          if (this.authService.userRole() === updated.nom) {
            this.authService.refreshMe().subscribe();
          }
        },
        error: (err) => {
          this.saving.set(false);
          this.errorMessage.set(
            err?.error?.message ?? 'Erreur lors de la mise à jour du rôle.',
          );
        },
      });
  }

  openDroitModal(): void {
    this.droitForm.reset({ code: '', description: '', categorie: 'Personnalisé' });
    this.errorMessage.set(null);
    this.showDroitModal.set(true);
  }

  closeDroitModal(): void {
    this.showDroitModal.set(false);
  }

  createDroit(): void {
    if (this.droitForm.invalid) {
      this.droitForm.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.errorMessage.set(null);
    this.roleService.createDroit(this.droitForm.getRawValue()).subscribe({
      next: (created) => {
        this.saving.set(false);
        this.showDroitModal.set(false);
        this.successMessage.set(`Droit « ${created.code} » ajouté dans MongoDB.`);
        this.loadData(true);
      },
      error: (err) => {
        this.saving.set(false);
        this.errorMessage.set(
          err?.error?.message ?? 'Impossible de créer ce droit.',
        );
      },
    });
  }
}
