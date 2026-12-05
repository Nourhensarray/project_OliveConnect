package tn.isims.oliveconnect.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.time.Instant;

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
        Double rendementEstime,
        Double niveauMaturite,
        Instant dateReleveMaturite
) {
    public VergerResponse(String id, String code, String nom, Boolean actif, String agriculteurId,
                          LocalisationDto localisation, List<ParcelleResponse> parcelles,
                          Double superficie, Integer nbArbres, StatutVergerDto statut,
                          Double rendementEstime) {
        this(id, code, nom, actif, agriculteurId, localisation, parcelles, superficie, nbArbres,
                statut, rendementEstime, null, null);
    }
}
