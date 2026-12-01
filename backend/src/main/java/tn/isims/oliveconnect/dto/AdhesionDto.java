package tn.isims.oliveconnect.dto;

import java.time.Instant;

public record AdhesionDto(
        String numeroAdherent,
        String adresse,
        Instant dateAdhesion
) {}
