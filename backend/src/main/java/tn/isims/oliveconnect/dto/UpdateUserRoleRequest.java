package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.NotNull;
import tn.isims.oliveconnect.entity.Role;

public record UpdateUserRoleRequest(
        @NotNull(message = "Le rôle est obligatoire")
        Role role
) {}
