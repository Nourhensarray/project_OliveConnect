export type StatutInscription = 'EN_ATTENTE' | 'VALIDEE' | 'REFUSEE';

export interface DemandeInscriptionCreatePayload {
  nom: string;
  prenom: string;
  email: string;
  telephone?: string;
  adresseVerger: string;
}

export interface DemandeInscription {
  id: string;
  nom: string;
  prenom: string;
  email: string;
  telephone?: string | null;
  adresseVerger: string;
  dateDemande: string;
  statut: StatutInscription;
  motifRefus?: string | null;
  traiteParId?: string | null;
  utilisateurId?: string | null;
}

export interface ValiderDemandeInscriptionPayload {
  motDePasseInitial: string;
}

export interface RefuserDemandeInscriptionPayload {
  motifRefus: string;
}
