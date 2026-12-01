package tn.isims.oliveconnect.dto;

import java.util.List;

public record DisponibiliteRessourceResponse(
        String ressourceId,
        boolean disponible,
        String motif,
        List<CalendrierSlotResponse> conflits
) {
}
