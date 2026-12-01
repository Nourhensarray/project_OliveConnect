package tn.isims.oliveconnect.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import tn.isims.oliveconnect.entity.StatutCollecte;

import java.time.LocalDate;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CollecteResponse(
        String id,
        LocalDate datePrevue,
        LocalDate dateReelle,
        Integer ordrePassage,
        Boolean urgente,
        Double quantiteEstimee,
        Double quantiteRecoltee,
        StatutCollecte statut,
        String agriculteurId,
        RefVergerDto verger,
        String demandeId,
        String alerteId,
        String tourneeId,
        List<SaisieResponse> saisies
) {
}
