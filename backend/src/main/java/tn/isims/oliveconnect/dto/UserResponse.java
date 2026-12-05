package tn.isims.oliveconnect.dto;

import java.time.Instant;

import tn.isims.oliveconnect.entity.Role;

public record UserResponse(
        String id,
        String nom,
        String prenom,
        String email,
        String telephone,
        Role role,
        String roleLibelle,
        boolean actif,
        Instant dateCreation,
        AdhesionDto adhesion,
        String pressoirId
) {}
