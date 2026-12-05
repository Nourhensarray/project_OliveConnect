package tn.isims.oliveconnect.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "alertes")
public class Alerte {

    @Id
    private ObjectId id;

    private String clientRequestId;

    private TypeAlerte type;
    private String description;
    private GeoJsonPoint position;
    private String photoUrl;
    private Boolean urgente;
    private StatutAlerte statut;
    private Instant dateSignalement;
    private Instant datePriseEnCharge;
    private Instant dateTraitement;
    private Instant dateCloture;
    private ObjectId agriculteurId;
    private RefVerger verger;
    private ObjectId traiteParId;
}
