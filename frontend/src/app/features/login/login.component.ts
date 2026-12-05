import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]],
  });

  constructor() {
    if (this.authService.isAuthenticated()) {
      this.router.navigate([this.authService.getDefaultRoute()]);
    }
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);

    this.authService.login(this.form.getRawValue()).subscribe({
      next: () => {
        this.loading.set(false);
        this.router.navigate([this.authService.getDefaultRoute()]);
      },
      error: (err) => {
        this.loading.set(false);
        const message =
          err?.error?.detail ??
          err?.error?.message ??
          (err?.status === 0
            ? 'Serveur indisponible. Vérifiez que le backend fonctionne sur le port 8081.'
            : err?.status === 401
              ? 'Adresse email ou mot de passe incorrect.'
              : err?.status === 403
                ? 'Ce compte est désactivé. Contactez un administrateur.'
                : 'Connexion impossible. Réessayez ou vérifiez la disponibilité du serveur.');
        this.errorMessage.set(message);
      },
    });
  }

  fillDemo(email: string, password: string): void {
    this.form.patchValue({ email, password });
    this.errorMessage.set(null);
  }
}
