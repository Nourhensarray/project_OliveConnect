package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateDroitRequest(
        @NotBlank(message = "Le code du droit est obligatoire")
        @Pattern(regexp = "^[A-Za-z0-9_]+$", message = "Le code ne doit contenir que des lettres, chiffres et _")
        String code,

        @NotBlank(message = "La description est obligatoire")
        String description,

        @NotBlank(message = "La catégorie est obligatoire")
        String categorie
) {}
