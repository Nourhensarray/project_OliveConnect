package tn.isims.oliveconnect.dto;

import tn.isims.oliveconnect.entity.StatutTournee;

import java.time.Instant;

public record CalendrierSlotResponse(
        String affectationId,
        String tourneeId,
        String tourneeCode,
        StatutTournee tourneeStatut,
        Instant dateDebut,
        Instant dateFin,
        Integer quantite
) {
}
