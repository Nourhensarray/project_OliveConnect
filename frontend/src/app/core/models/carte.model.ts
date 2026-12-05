import { LocalisationDto } from './verger.model';

export interface VergerCartePublique {
  localisation: LocalisationDto;
  statut: string | null;
  varietes: string[];
  niveauMaturite: number | null;
}

export interface CarteEnvironsResponse {
  meteo: Array<{
    dateMesure: string;
    position: LocalisationDto;
    temperature: number | null;
    pluviometrie: number | null;
    vitesseVent: number | null;
    prevision: boolean | null;
  }>;
  alertes: Array<{
    type: string;
    position: LocalisationDto;
    urgente: boolean;
    statut: string;
    dateSignalement: string;
  }>;
}
