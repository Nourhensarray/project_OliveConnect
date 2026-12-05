import { RefVerger } from './demande-recolte.model';
import { LocalisationDto } from './verger.model';

export type TypeAlerte = 'MATURITE' | 'PLUIE' | 'RAVAGEURS' | 'AUTRE';
export type StatutAlerte = 'NOUVELLE' | 'EN_TRAITEMENT' | 'TRAITEE' | 'CLOTUREE';

export interface AlerteCreateRequest {
  vergerId: string;
  clientRequestId: string;
  type: TypeAlerte;
  description?: string;
  position?: LocalisationDto;
  photoUrl?: string;
  urgente?: boolean;
}

export interface AlerteResponse {
  id: string;
  type: TypeAlerte;
  description?: string;
  position?: LocalisationDto;
  photoUrl?: string;
  urgente: boolean;
  statut: StatutAlerte;
  dateSignalement: string;
  datePriseEnCharge?: string;
  dateTraitement?: string;
  dateCloture?: string;
  agriculteurId: string;
  verger: RefVerger;
  traiteParId?: string;
}
