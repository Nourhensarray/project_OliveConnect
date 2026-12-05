import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { NotificationResponse } from '../../core/models/notification.model';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';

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
export class ShellComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly notificationService = inject(NotificationService);

  readonly notifications = signal<NotificationResponse[]>([]);
  readonly showNotifications = signal(false);
  readonly unreadCount = computed(
    () => this.notifications().filter((n) => !n.lue).length,
  );

  readonly navItems = computed<NavItem[]>(() => {
    this.authService.droits();
    this.authService.userRole();
    return [
      {
        label: 'Tableau de bord',
        route: '/dashboard',
        visible: this.authService.hasRole(['ADMINISTRATEUR', 'RESPONSABLE_COLLECTE', 'RESPONSABLE_PRESSOIR']),
      },
      {
        label: 'Mes vergers',
        route: '/vergers',
        visible: this.authService.hasRole(['AGRICULTEUR']),
      },
      {
        label: 'Déclarer une récolte',
        route: '/recoltes/declarer',
        visible: this.authService.hasRole(['AGRICULTEUR']),
      },
      {
        label: 'Mes collectes',
        route: '/recoltes/mes-collectes',
        visible: this.authService.hasRole(['AGRICULTEUR']),
      },
      {
        label: 'Alertes',
        route: '/alertes',
        visible: this.authService.hasRole(['AGRICULTEUR']),
      },
      {
        label: 'Carte détaillée',
        route: '/carte',
        visible: this.authService.hasRole(['AGRICULTEUR', 'RESPONSABLE_COLLECTE']),
      },
      {
        label: 'Demandes de récolte',
        route: '/responsable/demandes',
        visible: this.authService.hasRole(['RESPONSABLE_COLLECTE']),
      },
      {
        label: 'Alertes terrain',
        route: '/responsable/alertes',
        visible: this.authService.hasRole(['RESPONSABLE_COLLECTE']),
      },
      {
        label: 'Planifier tournées',
        route: '/responsable/tournees',
        visible: this.authService.hasRole(['RESPONSABLE_COLLECTE']),
      },
      {
        label: 'Mes tournées',
        route: '/chef/tournees',
        visible: this.authService.hasRole(['CHEF_EQUIPE']),
      },
      {
        label: 'Ressources & Calendrier',
        route: '/logistique/ressources',
        visible: this.authService.hasRole(['RESPONSABLE_LOGISTIQUE']),
      },
      {
        label: 'Gestion des comptes',
        route: '/users',
        visible: this.authService.hasRole(['ADMINISTRATEUR']),
      },
      {
        label: 'Demandes d’inscription',
        route: '/inscriptions',
        visible: this.authService.hasRole(['ADMINISTRATEUR']),
      },
      {
        label: 'Rôles & Droits',
        route: '/roles',
        visible: this.authService.hasRole(['ADMINISTRATEUR']),
      },
      {
        label: 'Imports & saisies',
        route: '/admin/imports',
        visible: this.authService.hasRole(['ADMINISTRATEUR', 'RESPONSABLE_LOGISTIQUE']),
      },
      {
        label: 'Supervision & sauvegardes',
        route: '/admin/supervision',
        visible: this.authService.hasRole(['ADMINISTRATEUR']),
      },
      {
        label: 'Capacité du pressoir',
        route: '/pressoir/capacites',
        visible: this.authService.hasRole(['RESPONSABLE_PRESSOIR']),
      },
      {
        label: 'Mon profil',
        route: '/profile',
        visible: true,
      },
    ].filter((item) => item.visible);
  });

  ngOnInit(): void {
    this.chargerNotifications();
  }

  chargerNotifications(): void {
    this.notificationService.mesNotifications().subscribe({
      next: (list) => this.notifications.set(list),
      error: () => this.notifications.set([]),
    });
  }

  toggleNotifications(): void {
    this.showNotifications.update((v) => !v);
    if (this.showNotifications()) {
      this.chargerNotifications();
    }
  }

  marquerLue(id: string): void {
    this.notificationService.marquerCommeLue(id).subscribe({
      next: (updated) => {
        this.notifications.update((list) =>
          list.map((n) => (n.id === updated.id ? updated : n)),
        );
      },
      error: () => {},
    });
  }

  logout(): void {
    this.authService.logout(true);
  }
}
