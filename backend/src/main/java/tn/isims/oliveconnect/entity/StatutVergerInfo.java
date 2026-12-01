package tn.isims.oliveconnect.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatutVergerInfo {

    private StatutVerger valeur;
    private SourceStatutVerger source;
    private String campagne;
    private Instant date;
}
