package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.isims.oliveconnect.entity.Role;

public record UpdateUserRequest(
        @NotBlank(message = "Le nom est obligatoire")
        String nom,

        @NotBlank(message = "Le prénom est obligatoire")
        String prenom,

        @Email(message = "Format d'email invalide")
        String email,

        String telephone,

        @NotNull(message = "Le rôle est obligatoire")
        Role role,

        String numeroAdherent,
        String adresse,
        String pressoirId
) {}
