package tn.isims.oliveconnect.dto;

import tn.isims.oliveconnect.entity.TypeOlive;

public record RefVarieteDto(
        String id,
        String code,
        String nom,
        TypeOlive typeOlive
) {
}
