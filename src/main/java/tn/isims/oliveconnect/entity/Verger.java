package tn.isims.oliveconnect.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "vergers")
public class Verger {

    @Id
    private ObjectId id;

    private String code;
    private String nom;
    private Boolean actif;
    private ObjectId agriculteurId;
    private GeoJsonPoint localisation;
    private List<Parcelle> parcelles;
    private Double superficie;
    private Integer nbArbres;
    private MaturiteVerger maturite;
    private StatutVergerInfo statut;
    private Double rendementEstime;
}
