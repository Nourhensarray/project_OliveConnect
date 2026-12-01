import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { AuthService } from '../../core/services/auth.service';

interface NavItem {
  label: string;
  route: string;
  visible: boolean;
}

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './shell.component.html',
  styleUrl: './shell.component.scss',
})
export class ShellComponent {
  readonly authService = inject(AuthService);

  readonly navItems = computed<NavItem[]>(() => {
    this.authService.droits();
    this.authService.userRole();
    return [
      {
        label: 'Tableau de bord',
        route: '/dashboard',
        visible: this.authService.hasDroit('CONSULTER_TABLEAU_BORD'),
      },
      {
        label: 'Vergers',
        route: '/vergers',
        visible: this.authService.hasAnyDroit([
          'CONSULTER_TOUS_VERGERS',
          'CONSULTER_SES_VERGERS',
        ]),
      },
      {
        label: 'Gestion des comptes',
        route: '/users',
        visible: this.authService.hasRole(['ADMINISTRATEUR']),
      },
      {
        label: 'Rôles & Droits',
        route: '/roles',
        visible: this.authService.hasRole(['ADMINISTRATEUR']),
      },
      {
        label: 'Mon profil',
        route: '/profile',
        visible: true,
      },
    ].filter((item) => item.visible);
  });

  logout(): void {
    this.authService.logout(true);
  }
}
