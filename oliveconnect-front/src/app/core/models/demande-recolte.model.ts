export type TypeRecolte = 'PLANIFIEE' | 'URGENTE';
export type StatutDemande = 'SOUMISE' | 'VALIDEE' | 'REFUSEE' | 'ANNULEE';

export interface VergerOption {
  id: string;
  code: string;
  nom: string;
  superficie: number;
  nbArbres: number;
}

export interface DemandeRecolteCreateRequest {
  vergerId: string;
  type: TypeRecolte;
  dateSouhaitee: string;
  quantiteEstimee?: number | null;
  photoUrl?: string | null;
  remarque?: string | null;
}

export interface RefVerger {
  id: string;
  code: string;
  nom: string;
}

export interface DemandeRecolteResponse {
  id: string;
  numeroSuivi: string;
  type: TypeRecolte;
  dateSouhaitee: string;
  quantiteEstimee?: number;
  photoUrl?: string;
  remarque?: string;
  statut: StatutDemande;
  motifRefus?: string;
  dateDeclaration: string;
  agriculteurId: string;
  verger: RefVerger;
}

export interface DemandeRecolteUpdateRequest {
  type: TypeRecolte;
  dateSouhaitee: string;
  quantiteEstimee?: number | null;
  remarque?: string | null;
}

export interface DemandeValidationRequest {
  datePrevue?: string;
}

export interface DemandeRefusRequest {
  motifRefus: string;
}
