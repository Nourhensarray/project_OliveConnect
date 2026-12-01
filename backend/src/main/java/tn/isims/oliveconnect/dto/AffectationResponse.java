package tn.isims.oliveconnect.dto;

import java.time.Instant;

public record AffectationResponse(
        String id,
        RefRessourceDto ressource,
        Instant dateDebut,
        Instant dateFin,
        Integer quantite
) {
}
