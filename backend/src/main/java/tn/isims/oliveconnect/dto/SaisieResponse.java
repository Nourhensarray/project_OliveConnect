package tn.isims.oliveconnect.dto;

import tn.isims.oliveconnect.entity.StatutVerger;

import java.time.Instant;

public record SaisieResponse(
        String id,
        Instant dateSaisie,
        Double quantite,
        StatutVerger statutVerger,
        String commentaire,
        Boolean corrigee
) {
}
