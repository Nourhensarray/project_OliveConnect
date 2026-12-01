package tn.isims.oliveconnect.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PressoirResponse(
        String id,
        String code,
        String nom,
        String adresse,
        LocalisationDto localisation,
        Double capaciteJournaliere
) {
}
