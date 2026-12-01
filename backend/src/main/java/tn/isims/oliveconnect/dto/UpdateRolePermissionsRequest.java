package tn.isims.oliveconnect.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateRolePermissionsRequest(
        @NotBlank(message = "Le libellé du rôle est obligatoire")
        String libelle,

        @NotNull(message = "La liste des droits est obligatoire")
        List<String> droits
) {}
