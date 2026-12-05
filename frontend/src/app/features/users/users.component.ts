import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';

import {
  ALL_ROLES,
  RegisterRequest,
  RoleName,
  UpdateUserRequest,
  User,
} from '../../core/models/auth.models';
import { AuthService } from '../../core/services/auth.service';
import { UserService } from '../../core/services/user.service';

@Component({
  selector: 'app-users',
  standalone: true,
  imports: [FormsModule, ReactiveFormsModule],
  templateUrl: './users.component.html',
  styleUrl: './users.component.scss',
})
export class UsersComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly userService = inject(UserService);
  readonly authService = inject(AuthService);

  readonly allRoles = ALL_ROLES;

  readonly users = signal<User[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly searchTerm = signal('');
  readonly roleFilter = signal<RoleName | ''>('');
  readonly statusFilter = signal<'' | 'true' | 'false'>('');

  readonly showUserModal = signal(false);
  readonly editingUser = signal<User | null>(null);
  readonly showResetModal = signal(false);
  readonly resetTarget = signal<User | null>(null);

  readonly isAgriculteurSelected = signal(false);
  readonly pressoirs = signal<Array<{id:string;code:string;nom:string}>>([]);
  readonly pressoirsLoadError = signal<string | null>(null);

  readonly userForm = this.fb.nonNullable.group({
    nom: ['', [Validators.required]],
    prenom: ['', [Validators.required]],
    email: ['', [Validators.required, Validators.email]],
    password: [''],
    telephone: [''],
    role: ['AGRICULTEUR' as RoleName, [Validators.required]],
    numeroAdherent: [''],
    adresse: [''],
    pressoirId: [''],
  });

  readonly resetForm = this.fb.nonNullable.group({
    newPassword: ['', [Validators.required, Validators.minLength(8)]],
  });

  readonly currentUserEmail = computed(() => this.authService.currentUser()?.email ?? '');

  ngOnInit(): void {
    this.userForm.controls.role.valueChanges.subscribe((role) => {
      this.isAgriculteurSelected.set(role === 'AGRICULTEUR');
      this.updatePressoirValidation(role);
    });
    this.loadUsers();
    this.userService.getPressoirs().subscribe({
      next: (rows) => {
        this.pressoirs.set(rows);
        this.pressoirsLoadError.set(null);
      },
      error: () => this.pressoirsLoadError.set('Impossible de charger la liste des pressoirs.'),
    });
  }

  loadUsers(): void {
    this.loading.set(true);
    this.userService
      .getAll({
        role: this.roleFilter(),
        actif: this.statusFilter(),
        search: this.searchTerm(),
      })
      .subscribe({
        next: (list) => {
          this.users.set(list);
          this.loading.set(false);
        },
        error: (err) => {
          this.loading.set(false);
          this.errorMessage.set(
            err?.error?.message ?? 'Impossible de charger les comptes utilisateurs.',
          );
        },
      });
  }

  openCreateModal(): void {
    this.editingUser.set(null);
    this.errorMessage.set(null);
    this.userForm.reset({
      nom: '',
      prenom: '',
      email: '',
      password: '',
      telephone: '',
      role: 'AGRICULTEUR',
      numeroAdherent: '',
      adresse: '',
      pressoirId: '',
    });
    this.userForm.controls.password.setValidators([
      Validators.required,
      Validators.minLength(8),
    ]);
    this.userForm.controls.password.updateValueAndValidity();
    this.isAgriculteurSelected.set(true);
    this.updatePressoirValidation('AGRICULTEUR');
    this.showUserModal.set(true);
  }

  openEditModal(user: User): void {
    this.editingUser.set(user);
    this.errorMessage.set(null);
    this.userForm.reset({
      nom: user.nom,
      prenom: user.prenom,
      email: user.email,
      password: '',
      telephone: user.telephone ?? '',
      role: user.role,
      numeroAdherent: user.adhesion?.numeroAdherent ?? '',
      adresse: user.adhesion?.adresse ?? '',
      pressoirId: user.pressoirId ?? '',
    });
    this.userForm.controls.password.clearValidators();
    this.userForm.controls.password.updateValueAndValidity();
    this.isAgriculteurSelected.set(user.role === 'AGRICULTEUR');
    this.updatePressoirValidation(user.role);
    this.showUserModal.set(true);
  }

  closeUserModal(): void {
    this.showUserModal.set(false);
  }

  saveUser(): void {
    if (this.userForm.invalid) {
      this.userForm.markAllAsTouched();
      this.errorMessage.set('Vérifie les champs signalés : l’email doit être valide et le mot de passe contenir au moins 8 caractères.');
      return;
    }

    this.saving.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);
    const val = this.userForm.getRawValue();
    const editing = this.editingUser();

    if (!editing) {
      const payload: RegisterRequest = {
        nom: val.nom,
        prenom: val.prenom,
        email: val.email,
        password: val.password,
        telephone: val.telephone || undefined,
        role: val.role,
        numeroAdherent: val.role === 'AGRICULTEUR' ? val.numeroAdherent || undefined : undefined,
        adresse: val.role === 'AGRICULTEUR' ? val.adresse || undefined : undefined,
        pressoirId: val.role === 'RESPONSABLE_PRESSOIR' ? val.pressoirId || undefined : undefined,
      };
      this.userService.create(payload).subscribe({
        next: (created) => {
          this.saving.set(false);
          this.showUserModal.set(false);
          this.successMessage.set(`Compte créé pour ${created.prenom} ${created.nom}.`);
          this.loadUsers();
        },
        error: (err) => {
          this.saving.set(false);
          this.errorMessage.set(this.extractError(err));
        },
      });
    } else {
      const payload: UpdateUserRequest = {
        nom: val.nom,
        prenom: val.prenom,
        email: val.email,
        telephone: val.telephone || undefined,
        role: val.role,
        numeroAdherent: val.role === 'AGRICULTEUR' ? val.numeroAdherent || undefined : undefined,
        adresse: val.role === 'AGRICULTEUR' ? val.adresse || undefined : undefined,
        pressoirId: val.role === 'RESPONSABLE_PRESSOIR' ? val.pressoirId || undefined : undefined,
      };
      this.userService.update(editing.id, payload).subscribe({
        next: (updated) => {
          this.saving.set(false);
          this.showUserModal.set(false);
          this.successMessage.set(`Compte mis à jour pour ${updated.prenom} ${updated.nom}.`);
          this.loadUsers();
        },
        error: (err) => {
          this.saving.set(false);
          this.errorMessage.set(this.extractError(err));
        },
      });
    }
  }

  private updatePressoirValidation(role: RoleName): void {
    const control = this.userForm.controls.pressoirId;
    if (role === 'RESPONSABLE_PRESSOIR') {
      control.setValidators([Validators.required]);
    } else {
      control.clearValidators();
    }
    control.updateValueAndValidity({ emitEvent: false });
  }

  onRoleQuickChange(user: User, newRole: RoleName): void {
    if (user.role === newRole) {
      return;
    }
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.userService.updateRole(user.id, newRole).subscribe({
      next: (updated) => {
        this.successMessage.set(
          `Rôle de ${updated.prenom} ${updated.nom} changé vers ${updated.roleLibelle}.`,
        );
        this.loadUsers();
      },
      error: (err) => {
        this.errorMessage.set(this.extractError(err));
        this.loadUsers();
      },
    });
  }

  toggleStatus(user: User): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);

    const request$ = user.actif
      ? this.userService.deactivate(user.id)
      : this.userService.activate(user.id);

    request$.subscribe({
      next: () => {
        this.successMessage.set(
          user.actif
            ? `Le compte de ${user.prenom} ${user.nom} a été désactivé.`
            : `Le compte de ${user.prenom} ${user.nom} a été réactivé.`,
        );
        this.loadUsers();
      },
      error: (err) => {
        this.errorMessage.set(this.extractError(err));
      },
    });
  }

  openResetModal(user: User): void {
    this.resetTarget.set(user);
    this.resetForm.reset({ newPassword: '' });
    this.errorMessage.set(null);
    this.showResetModal.set(true);
  }

  closeResetModal(): void {
    this.showResetModal.set(false);
  }

  submitResetPassword(): void {
    const target = this.resetTarget();
    if (!target || this.resetForm.invalid) {
      this.resetForm.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.userService
      .resetPassword(target.id, this.resetForm.controls.newPassword.value)
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.showResetModal.set(false);
          this.successMessage.set(
            `Mot de passe réinitialisé pour ${target.prenom} ${target.nom}.`,
          );
        },
        error: (err) => {
          this.saving.set(false);
          this.errorMessage.set(this.extractError(err));
        },
      });
  }

  isSelf(user: User): boolean {
    return user.email.toLowerCase() === this.currentUserEmail().toLowerCase();
  }

  private extractError(err: { error?: Record<string, string> }): string {
    if (err?.error?.['message']) {
      return err.error['message'];
    }
    if (err?.error && typeof err.error === 'object') {
      const first = Object.values(err.error)[0];
      if (first) {
        return first;
      }
    }
    return 'Une erreur est survenue lors de l’opération.';
  }
}
