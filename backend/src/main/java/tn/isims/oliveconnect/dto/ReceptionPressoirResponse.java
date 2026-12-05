package tn.isims.oliveconnect.dto;

import java.time.Instant;
import tn.isims.oliveconnect.entity.QualiteOlive;

public record ReceptionPressoirResponse(
        String id,
        String tourneeId,
        String codeTournee,
        String codeBenne,
        Instant dateReception,
        double poidsNet,
        double quantiteChargee,
        QualiteOlive qualite,
        Double acidite,
        Double tauxRemplissage,
        Double ecartDeclare,
        boolean ecartImportant
) {
}
