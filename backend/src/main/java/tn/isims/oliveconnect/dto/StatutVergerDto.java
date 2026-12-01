package tn.isims.oliveconnect.dto;

import tn.isims.oliveconnect.entity.SourceStatutVerger;
import tn.isims.oliveconnect.entity.StatutVerger;

import java.time.Instant;

public record StatutVergerDto(
        StatutVerger valeur,
        SourceStatutVerger source,
        String campagne,
        Instant date
) {
}
