package tn.isims.oliveconnect.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import tn.isims.oliveconnect.entity.StatutAlerte;
import tn.isims.oliveconnect.entity.TypeAlerte;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AlerteResponse(
        String id,
        TypeAlerte type,
        String description,
        LocalisationDto position,
        String photoUrl,
        Boolean urgente,
        StatutAlerte statut,
        Instant dateSignalement,
        Instant datePriseEnCharge,
        Instant dateTraitement,
        Instant dateCloture,
        String agriculteurId,
        RefVergerDto verger,
        String traiteParId
) {
}
