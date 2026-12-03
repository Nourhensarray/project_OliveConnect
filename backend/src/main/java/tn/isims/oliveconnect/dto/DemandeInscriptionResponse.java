package tn.isims.oliveconnect.dto;

import java.time.Instant;

import tn.isims.oliveconnect.entity.StatutInscription;

public record DemandeInscriptionResponse(
        String id,
        String nom,
        String prenom,
        String email,
        String telephone,
        String adresseVerger,
        Instant dateDemande,
        StatutInscription statut,
        String motifRefus,
        String traiteParId,
        String utilisateurId
) {}
