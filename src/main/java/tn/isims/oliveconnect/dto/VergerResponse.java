package tn.isims.oliveconnect.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record VergerResponse(
        String id,
        String code,
        String nom,
        Boolean actif,
        String agriculteurId,
        LocalisationDto localisation,
        List<ParcelleResponse> parcelles,
        Double superficie,
        Integer nbArbres,
        StatutVergerDto statut,
        Double rendementEstime
) {
}
