import { Routes } from '@angular/router';
import { MesTourneesComponent } from './features/chef/mes-tournees/mes-tournees.component';
import { GestionRessourcesComponent } from './features/logistique/gestion-ressources/gestion-ressources.component';
import { DeclarerRecolteComponent } from './features/recoltes/declarer-recolte/declarer-recolte.component';
import { MesCollectesComponent } from './features/recoltes/mes-collectes/mes-collectes.component';
import { DemandesCollecteComponent } from './features/responsable/demandes-collecte/demandes-collecte.component';
import { PlanifierTourneeComponent } from './features/responsable/planifier-tournee/planifier-tournee.component';
import { GestionVergersComponent } from './features/vergers/gestion-vergers/gestion-vergers.component';

export const routes: Routes = [
  { path: '', redirectTo: 'recoltes/declarer', pathMatch: 'full' },
  { path: 'recoltes/declarer', component: DeclarerRecolteComponent },
  { path: 'recoltes/mes-collectes', component: MesCollectesComponent },
  { path: 'vergers', component: GestionVergersComponent },
  { path: 'responsable/demandes', component: DemandesCollecteComponent },
  { path: 'responsable/tournees', component: PlanifierTourneeComponent },
  { path: 'chef/tournees', component: MesTourneesComponent },
  { path: 'logistique/ressources', component: GestionRessourcesComponent },
];
