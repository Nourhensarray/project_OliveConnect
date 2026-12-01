package tn.isims.oliveconnect.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import tn.isims.oliveconnect.entity.TypeOlive;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record VarieteResponse(
        String id,
        String code,
        String nom,
        TypeOlive typeOlive,
        Double rendementMoyen,
        String periodeRecolte
) {
}
