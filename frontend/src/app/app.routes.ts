import { Routes } from '@angular/router';

import { authGuard } from './core/guards/auth.guard';
import { roleGuard } from './core/guards/role.guard';
import { ShellComponent } from './features/layout/shell.component';
import { LoginComponent } from './features/login/login.component';
import { UnauthorizedComponent } from './features/unauthorized/unauthorized.component';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () => import('./features/landing/landing.component').then((m) => m.LandingComponent),
  },
  { path: 'login', component: LoginComponent },
  {
    path: 'demande-inscription',
    loadComponent: () => import('./features/inscription-publique/inscription-publique.component').then((m) => m.InscriptionPubliqueComponent),
  },
  {
    path: 'carte-publique',
    loadComponent: () => import('./features/carte/carte-publique.component').then((m) => m.CartePubliqueComponent),
  },
  {
    path: '',
    component: ShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRATEUR', 'RESPONSABLE_COLLECTE', 'RESPONSABLE_PRESSOIR'] },
        loadComponent: () =>
          import('./features/dashboard/dashboard.component').then(
            (m) => m.DashboardComponent,
          ),
      },
      {
        path: 'vergers',
        canActivate: [roleGuard],
        data: { roles: ['AGRICULTEUR'] },
        loadComponent: () =>
          import('./features/vergers/gestion-vergers/gestion-vergers.component').then(
            (m) => m.GestionVergersComponent,
          ),
      },
      {
        path: 'recoltes/declarer',
        canActivate: [roleGuard],
        data: { roles: ['AGRICULTEUR'] },
        loadComponent: () =>
          import('./features/recoltes/declarer-recolte/declarer-recolte.component').then(
            (m) => m.DeclarerRecolteComponent,
          ),
      },
      {
        path: 'recoltes/mes-collectes',
        canActivate: [roleGuard],
        data: { roles: ['AGRICULTEUR'] },
        loadComponent: () =>
          import('./features/recoltes/mes-collectes/mes-collectes.component').then(
            (m) => m.MesCollectesComponent,
          ),
      },
      {
        path: 'alertes',
        canActivate: [roleGuard],
        data: { roles: ['AGRICULTEUR'] },
        loadComponent: () =>
          import('./features/alertes/mes-alertes/mes-alertes.component').then(
            (m) => m.MesAlertesComponent,
          ),
      },
      {
        path: 'carte',
        canActivate: [roleGuard],
        data: { roles: ['AGRICULTEUR', 'RESPONSABLE_COLLECTE'] },
        loadComponent: () =>
          import('./features/carte/carte-vergers.component').then(
            (m) => m.CarteVergersComponent,
          ),
      },
      {
        path: 'responsable/demandes',
        canActivate: [roleGuard],
        data: { roles: ['RESPONSABLE_COLLECTE'] },
        loadComponent: () =>
          import('./features/responsable/demandes-collecte/demandes-collecte.component').then(
            (m) => m.DemandesCollecteComponent,
          ),
      },
      {
        path: 'responsable/alertes',
        canActivate: [roleGuard],
        data: { roles: ['RESPONSABLE_COLLECTE'] },
        loadComponent: () =>
          import('./features/responsable/traiter-alertes/traiter-alertes.component').then(
            (m) => m.TraiterAlertesComponent,
          ),
      },
      {
        path: 'responsable/tournees',
        canActivate: [roleGuard],
        data: { roles: ['RESPONSABLE_COLLECTE'] },
        loadComponent: () =>
          import('./features/responsable/planifier-tournee/planifier-tournee.component').then(
            (m) => m.PlanifierTourneeComponent,
          ),
      },
      {
        path: 'chef/tournees',
        canActivate: [roleGuard],
        data: { roles: ['CHEF_EQUIPE'] },
        loadComponent: () =>
          import('./features/chef/mes-tournees/mes-tournees.component').then(
            (m) => m.MesTourneesComponent,
          ),
      },
      {
        path: 'logistique/ressources',
        canActivate: [roleGuard],
        data: { roles: ['RESPONSABLE_LOGISTIQUE'] },
        loadComponent: () =>
          import('./features/logistique/gestion-ressources/gestion-ressources.component').then(
            (m) => m.GestionRessourcesComponent,
          ),
      },
      {
        path: 'users',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRATEUR'] },
        loadComponent: () =>
          import('./features/users/users.component').then(
            (m) => m.UsersComponent,
          ),
      },
      {
        path: 'inscriptions',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRATEUR'] },
        loadComponent: () =>
          import('./features/inscriptions/inscriptions.component').then(
            (m) => m.InscriptionsComponent,
          ),
      },
      {
        path: 'roles',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRATEUR'] },
        loadComponent: () =>
          import('./features/roles/roles.component').then(
            (m) => m.RolesComponent,
          ),
      },
      {
        path: 'admin/imports',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRATEUR', 'RESPONSABLE_LOGISTIQUE'] },
        loadComponent: () => import('./features/imports.component').then((m) => m.ImportsComponent),
      },
      {
        path: 'admin/supervision',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRATEUR'] },
        loadComponent: () => import('./features/supervision.component').then((m) => m.SupervisionComponent),
      },
      {
        path: 'pressoir/capacites',
        canActivate: [roleGuard],
        data: { roles: ['RESPONSABLE_PRESSOIR'] },
        loadComponent: () => import('./features/capacites-pressoir.component').then((m) => m.CapacitesPressoirComponent),
      },
      {
        path: 'profile',
        loadComponent: () =>
          import('./features/profile/profile.component').then(
            (m) => m.ProfileComponent,
          ),
      },
      { path: 'unauthorized', component: UnauthorizedComponent },
    ],
  },
  { path: '**', redirectTo: '' },
];
