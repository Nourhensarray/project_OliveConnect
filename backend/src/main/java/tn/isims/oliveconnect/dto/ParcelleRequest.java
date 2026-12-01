package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ParcelleRequest(
        @NotBlank(message = "Le code de la parcelle est obligatoire")
        String code,

        @NotNull(message = "La superficie de la parcelle est obligatoire")
        @Positive(message = "La superficie doit etre strictement positive")
        Double superficie,

        @NotNull(message = "Le nombre d'arbres est obligatoire")
        @PositiveOrZero(message = "Le nombre d'arbres doit etre positif ou nul")
        Integer nbArbres,

        @NotBlank(message = "La variete est obligatoire")
        String varieteId
) {
}
