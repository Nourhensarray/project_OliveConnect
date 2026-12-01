package tn.isims.oliveconnect.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public record TourneeCreateRequest(
        String code,

        @NotNull(message = "L'heure de debut est obligatoire")
        Instant heureDebut,

        @NotNull(message = "L'heure de fin est obligatoire")
        Instant heureFin,

        @NotBlank(message = "Le chef d'equipe est obligatoire")
        String chefEquipeId,

        @NotBlank(message = "Le pressoir est obligatoire")
        String pressoirId,

        @NotEmpty(message = "Selectionnez au moins une collecte a planifier")
        List<String> collecteIds,

        @Valid
        List<AffectationRequest> affectations
) {
}
