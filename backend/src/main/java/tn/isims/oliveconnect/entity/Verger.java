package tn.isims.oliveconnect.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "vergers")
@CompoundIndexes({
        @CompoundIndex(
                name = "parcelles.code_1",
                def = "{'parcelles.code': 1}",
                unique = true,
                partialFilter = "{'parcelles.code': {$type: 'string'}}"
        )
})
public class Verger {

    @Id
    private ObjectId id;

    @Indexed(name = "code_1", unique = true)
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
