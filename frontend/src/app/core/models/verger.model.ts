export type StatutVerger = 'NON_MUR' | 'MATURE' | 'EN_RECOLTE' | 'RECOLTE';
export type SourceStatutVerger = 'INITIAL' | 'DEMANDE' | 'TOURNEE';
export type TypeOlive = 'TABLE' | 'HUILE' | 'MIXTE';

export interface LocalisationDto {
  longitude: number;
  latitude: number;
}

export interface RefVarieteDto {
  id: string;
  code: string;
  nom: string;
  typeOlive: TypeOlive;
}

export interface VarieteResponse {
  id: string;
  code: string;
  nom: string;
  typeOlive: TypeOlive;
  rendementMoyen?: number;
  periodeRecolte?: string;
}

export interface ParcelleRequest {
  code: string;
  superficie: number;
  nbArbres: number;
  varieteId: string;
}

export interface ParcelleResponse {
  code: string;
  superficie: number;
  nbArbres: number;
  variete: RefVarieteDto;
}

export interface StatutVergerDto {
  valeur: StatutVerger;
  source: SourceStatutVerger;
  campagne: string;
  date: string;
}

export interface VergerSaveRequest {
  code: string;
  nom: string;
  localisation: LocalisationDto;
  parcelles: ParcelleRequest[];
  statutInitial?: StatutVerger;
  campagne?: string;
  rendementEstime?: number;
}

export interface VergerResponse {
  id: string;
  code: string;
  nom: string;
  actif: boolean;
  agriculteurId: string;
  localisation: LocalisationDto;
  parcelles: ParcelleResponse[];
  superficie: number;
  nbArbres: number;
  statut?: StatutVergerDto;
  rendementEstime?: number;
  niveauMaturite?: number;
  dateReleveMaturite?: string;
}

export interface VergerCarteResponse extends Omit<VergerResponse, 'parcelles'> {
  varietes: string[];
}
