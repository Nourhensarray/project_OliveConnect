package tn.isims.oliveconnect.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import tn.isims.oliveconnect.entity.StatutTournee;

import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TourneeResponse(
        String id,
        String code,
        Instant heureDebut,
        Instant heureFin,
        StatutTournee statut,
        Double quantiteTotale,
        RefUserDto chefEquipe,
        String planifieParId,
        RefPressoirDto pressoir,
        List<AffectationResponse> affectations,
        List<CollecteResponse> collectes
) {
}
