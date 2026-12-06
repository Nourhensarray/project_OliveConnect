import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { environment } from '../../../environments/environment';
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
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        this.errorMessage.set(this.formatLoginError(err));
      },
    });
  }

  fillDemo(email: string, password: string): void {
    this.form.patchValue({ email, password });
    this.errorMessage.set(null);
  }

  private formatLoginError(err: HttpErrorResponse): string {
    const serverMessage = err?.error?.detail ?? err?.error?.message;
    if (serverMessage) {
      return serverMessage;
    }

    if (typeof navigator !== 'undefined' && navigator.onLine === false) {
      return 'Connexion réseau absente. Vérifiez votre accès Internet.';
    }

    if (err?.status === 0) {
      if (environment.production && environment.apiUrl) {
        return `Connexion au backend impossible (${environment.apiUrl}). Cause probable : erreur CORS, service Render en veille/démarrage, ou erreur réseau.`;
      }
      return 'Serveur backend local inaccessible. Vérifiez qu’il est démarré sur le port 8081.';
    }

    if (err?.status === 401) {
      return 'Adresse email ou mot de passe incorrect.';
    }

    if (err?.status === 403) {
      return 'Accès refusé ou compte désactivé. Contactez un administrateur.';
    }

    if (err?.status === 503) {
      return 'Service temporairement indisponible (base de données MongoDB ou serveur en cours de démarrage).';
    }

    if (err?.status >= 500) {
      return `Erreur serveur (${err.status}) lors de l’authentification. Vérifiez les logs du backend.`;
    }

    return `Connexion impossible (code HTTP ${err?.status ?? 'inconnu'}).`;
  }
}
