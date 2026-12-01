package tn.isims.oliveconnect.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import tn.isims.oliveconnect.entity.StatutDemande;
import tn.isims.oliveconnect.entity.TypeRecolte;

import java.time.Instant;
import java.time.LocalDate;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DemandeRecolteResponse(
        String id,
        String numeroSuivi,
        TypeRecolte type,
        LocalDate dateSouhaitee,
        Double quantiteEstimee,
        String photoUrl,
        String remarque,
        StatutDemande statut,
        String motifRefus,
        Instant dateDeclaration,
        String agriculteurId,
        RefVergerDto verger
) {
}
