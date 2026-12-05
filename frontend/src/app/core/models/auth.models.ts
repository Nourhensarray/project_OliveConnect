export type RoleName =
  | 'ADMINISTRATEUR'
  | 'AGRICULTEUR'
  | 'RESPONSABLE_COLLECTE'
  | 'CHEF_EQUIPE'
  | 'RESPONSABLE_LOGISTIQUE'
  | 'RESPONSABLE_PRESSOIR';

export const ROLE_LABELS: Record<RoleName, string> = {
  ADMINISTRATEUR: 'Administrateur',
  AGRICULTEUR: 'Agriculteur',
  RESPONSABLE_COLLECTE: 'Responsable de collecte',
  CHEF_EQUIPE: "Chef d'équipe",
  RESPONSABLE_LOGISTIQUE: 'Responsable logistique',
  RESPONSABLE_PRESSOIR: 'Responsable du pressoir',
};

export const ALL_ROLES: { value: RoleName; label: string }[] = (
  Object.keys(ROLE_LABELS) as RoleName[]
).map((value) => ({ value, label: ROLE_LABELS[value] }));

export interface Adhesion {
  numeroAdherent: string;
  adresse?: string;
  dateAdhesion: string;
}

export interface User {
  id: string;
  nom: string;
  prenom: string;
  email: string;
  telephone?: string;
  role: RoleName;
  roleLibelle: string;
  pressoirId?: string | null;
  actif: boolean;
  dateCreation?: string;
  adhesion?: Adhesion | null;
}

export interface AuthResponse {
  token: string | null;
  type: string;
  user: User;
  droits: string[];
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  nom: string;
  prenom: string;
  email: string;
  password: string;
  telephone?: string;
  role: RoleName;
  pressoirId?: string;
  numeroAdherent?: string;
  adresse?: string;
}

export interface UpdateUserRequest {
  nom: string;
  prenom: string;
  email?: string;
  telephone?: string;
  role: RoleName;
  pressoirId?: string;
  numeroAdherent?: string;
  adresse?: string;
}

export interface Droit {
  code: string;
  description: string;
  categorie: string;
}

export interface CreateDroitRequest {
  code: string;
  description: string;
  categorie: string;
}

export interface RoleConfig {
  nom: RoleName;
  libelle: string;
  droits: string[];
  userCount: number;
}

export interface CreateVergerRequest {
  code: string;
  nom: string;
  agriculteurId?: string;
  region?: string;
  superficie: number;
  nbArbres: number;
  varietePrincipale?: string;
  statutMaturite?: string;
}

export interface DashboardData {
  role: RoleName;
  roleLibelle: string;
  droits: string[];
  totalUtilisateurs: number;
  utilisateursActifs: number;
  totalVergersAccessibles: number;
  totalRoles: number;
  repartitionParRole: Record<string, number>;
  modulesAccessibles: string[];
}

export interface Verger {
  id: string;
  code: string;
  nom: string;
  actif: boolean;
  agriculteurId: string;
  agriculteurNom: string;
  region: string;
  superficie: number;
  nbArbres: number;
  varietePrincipale: string;
  statutMaturite: string;
}

export interface RendementVergerKpi {
  vergerId: string;
  vergerCode: string;
  vergerNom: string;
  superficieHa: number;
  nbArbres: number;
  quantiteEstimeeKg: number;
  quantiteRecolteeKg: number;
  rendementKgParHa: number;
  rendementKgParArbre: number;
  tauxRealisationPct: number;
  nbCollectes: number;
}

export interface DelaiCollecteKpi {
  vergerId: string;
  vergerCode: string;
  vergerNom: string;
  nbCollectesTerminees: number;
  nbCollectesATemps: number;
  delaiMoyenHeures: number;
  delaiMinHeures: number;
  delaiMaxHeures: number;
  tauxRespectDelaiPct: number;
}

export interface TauxRemplissageBenneKpi {
  benneId: string;
  benneCode: string;
  capaciteMaxKg: number;
  capaciteTotaleKg: number;
  nbReceptions: number;
  poidsNetTotalKg: number;
  tauxRemplissageMoyenPct: number;
}

export interface PerformanceDashboardData {
  dateDebut: string;
  dateFin: string;
  donneesScopedParAgriculteur: boolean;
  donneesScopedParPressoir: boolean;
  totalCollectesTerminees: number;
  totalQuantiteRecolteeKg: number;
  rendementMoyenKgParHa: number;
  delaiMoyenCollecteHeures: number;
  tauxRespectDelaiGlobalPct: number;
  totalReceptionsPressoir: number;
  tauxRemplissageMoyenPct: number;
  rendementsParVerger: RendementVergerKpi[];
  delaisParVerger: DelaiCollecteKpi[];
  remplissageParBenne: TauxRemplissageBenneKpi[];
}

