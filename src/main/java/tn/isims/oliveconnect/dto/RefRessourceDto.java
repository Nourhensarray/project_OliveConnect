package tn.isims.oliveconnect.dto;

import tn.isims.oliveconnect.entity.TypeRessource;

public record RefRessourceDto(
        String id,
        String code,
        String libelle,
        TypeRessource type
) {
}
