import { RefVerger } from './demande-recolte.model';
import { StatutVerger } from './verger.model';

export type StatutCollecte =
  | 'A_PLANIFIER'
  | 'PLANIFIEE'
  | 'EN_COURS'
  | 'TERMINEE'
  | 'ANNULEE';

export interface SaisieRequest {
  quantite: number;
  statutVerger: StatutVerger;
  commentaire?: string;
  terminerCollecte?: boolean;
}

export interface SaisieResponse {
  id: string;
  dateSaisie: string;
  quantite: number;
  statutVerger: StatutVerger;
  commentaire?: string;
  corrigee: boolean;
}

export interface CollecteUpdateRequest {
  datePrevue: string;
  quantiteEstimee?: number | null;
}

export interface CollecteResponse {
  id: string;
  datePrevue: string;
  dateReelle?: string;
  ordrePassage?: number;
  urgente: boolean;
  quantiteEstimee?: number;
  quantiteRecoltee?: number;
  statut: StatutCollecte;
  agriculteurId: string;
  verger: RefVerger;
  demandeId?: string;
  alerteId?: string;
  tourneeId?: string;
  saisies?: SaisieResponse[];
}
