package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record AffectationRequest(
        @NotBlank(message = "La ressource est obligatoire")
        String ressourceId,

        Instant dateDebut,
        Instant dateFin,

        @NotNull(message = "La quantite est obligatoire")
        @Min(value = 1, message = "La quantite doit etre au moins 1")
        Integer quantite
) {
}
