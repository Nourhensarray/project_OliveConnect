package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record CreateVergerRequest(
        @NotBlank(message = "Le code du verger est obligatoire")
        String code,

        @NotBlank(message = "Le nom du verger est obligatoire")
        String nom,

        String agriculteurId,

        String region,

        @Positive(message = "La superficie doit être supérieure à 0")
        double superficie,

        @Min(value = 1, message = "Le nombre d'arbres doit être d'au moins 1")
        int nbArbres,

        String varietePrincipale,

        String statutMaturite,

        Double longitude,

        Double latitude
) {}
