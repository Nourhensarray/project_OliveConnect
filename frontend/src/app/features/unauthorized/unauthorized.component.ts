import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-unauthorized',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="unauth-wrap">
      <div class="card unauth-card">
        <div class="code-403">403</div>
        <h1>Accès refusé</h1>
        <p>
          Votre rôle ou vos droits actuels ne permettent pas d'accéder à cette page.
        </p>
        <a [routerLink]="authService.getDefaultRoute()" class="btn btn-primary">
          Retour à mon espace autorisé
        </a>
      </div>
    </div>
  `,
  styles: `
    .unauth-wrap {
      min-height: 70vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 1.5rem;
    }
    .unauth-card {
      max-width: 460px;
      padding: 2rem;
      text-align: center;
    }
    .code-403 {
      font-size: 2.5rem;
      font-weight: 800;
      color: var(--danger-700);
    }
    h1 {
      margin: 0.35rem 0 0.5rem;
      color: var(--olive-900);
    }
    p {
      color: var(--text-muted);
      margin-bottom: 1.25rem;
    }
  `,
})
export class UnauthorizedComponent {
  readonly authService = inject(AuthService);
}
