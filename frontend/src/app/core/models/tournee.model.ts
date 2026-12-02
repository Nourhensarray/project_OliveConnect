import { CollecteResponse } from './collecte.model';

export type StatutTournee = 'PLANIFIEE' | 'DEMARREE' | 'TERMINEE' | 'ANNULEE';
export type TypeRessource = 'OUVRIER' | 'TRACTEUR' | 'BENNE' | 'MATERIEL';
export type EtatRessource = 'DISPONIBLE' | 'MAINTENANCE' | 'HORS_SERVICE';
export type TypeMateriel = 'FILET' | 'VIBRATEUR';

export interface PressoirResponse {
  id: string;
  code: string;
  nom: string;
  adresse?: string;
  capaciteJournaliere: number;
}

export interface RessourceResponse {
  id: string;
  type: TypeRessource;
  code: string;
  libelle: string;
  etat: EtatRessource;
  nom?: string;
  prenom?: string;
  telephone?: string;
  specialite?: string;
  immatriculation?: string;
  capaciteTraction?: number;
  capaciteMax?: number;
  chargeActuelle?: number;
  typeMateriel?: TypeMateriel;
  quantiteStock?: number;
  seuilApprovisionnement?: number;
}

export interface RessourceSaveRequest {
  type: TypeRessource;
  code: string;
  libelle: string;
  etat?: EtatRessource;
  nom?: string;
  prenom?: string;
  telephone?: string;
  specialite?: string;
  immatriculation?: string;
  capaciteTraction?: number;
  capaciteMax?: number;
  chargeActuelle?: number;
  typeMateriel?: TypeMateriel;
  quantiteStock?: number;
  seuilApprovisionnement?: number;
}

export interface CalendrierSlotResponse {
  affectationId: string;
  tourneeId: string;
  tourneeCode: string;
  tourneeStatut: StatutTournee;
  dateDebut: string;
  dateFin: string;
  quantite: number;
}

export interface DisponibiliteRessourceResponse {
  ressourceId: string;
  disponible: boolean;
  motif?: string;
  conflits: CalendrierSlotResponse[];
}

export interface ChefEquipeOption {
  id: string;
  nom: string;
  prenom: string;
  email: string;
}

export interface AffectationRequest {
  ressourceId: string;
  quantite: number;
}

export interface TourneeCreateRequest {
  code?: string;
  heureDebut: string;
  heureFin: string;
  chefEquipeId: string;
  pressoirId: string;
  collecteIds: string[];
  affectations: AffectationRequest[];
}

export interface RefUserDto {
  id: string;
  nom: string;
  prenom: string;
}

export interface RefPressoirDto {
  id: string;
  code: string;
  nom: string;
}

export interface RefRessourceDto {
  id: string;
  code: string;
  libelle: string;
  type: TypeRessource;
}

export interface AffectationResponse {
  id: string;
  ressource: RefRessourceDto;
  dateDebut: string;
  dateFin: string;
  quantite: number;
}

export interface TourneeResponse {
  id: string;
  code: string;
  heureDebut: string;
  heureFin: string;
  statut: StatutTournee;
  quantiteTotale?: number;
  chefEquipe: RefUserDto;
  planifieParId: string;
  pressoir: RefPressoirDto;
  affectations: AffectationResponse[];
  collectes: CollecteResponse[];
}
