package tn.isims.oliveconnect.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tn.isims.oliveconnect.entity.StatutVerger;

import java.util.List;

public record VergerSaveRequest(
        @NotBlank(message = "Le code du verger est obligatoire")
        String code,

        @NotBlank(message = "Le nom du verger est obligatoire")
        String nom,

        @NotNull(message = "La localisation est obligatoire")
        @Valid
        LocalisationDto localisation,

        @NotNull(message = "Les parcelles sont obligatoires")
        @Size(min = 1, max = 50, message = "Un verger doit contenir entre 1 et 50 parcelles")
        @Valid
        List<ParcelleRequest> parcelles,

        StatutVerger statutInitial,

        @Pattern(regexp = "^[0-9]{4}-[0-9]{4}$", message = "La campagne doit respecter le format AAAA-AAAA")
        String campagne,

        @PositiveOrZero(message = "Le rendement estime doit etre positif ou nul")
        Double rendementEstime
) {
}
