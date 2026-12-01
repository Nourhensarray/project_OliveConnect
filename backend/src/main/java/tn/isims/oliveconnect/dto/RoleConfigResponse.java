package tn.isims.oliveconnect.dto;

import java.util.List;

public record RoleConfigResponse(
        String nom,
        String libelle,
        List<String> droits,
        long userCount
) {}
