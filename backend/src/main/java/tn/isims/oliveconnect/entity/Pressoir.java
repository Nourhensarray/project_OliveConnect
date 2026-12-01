package tn.isims.oliveconnect.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "pressoirs")
public class Pressoir {

    @Id
    private ObjectId id;

    private String code;
    private String nom;
    private String adresse;
    private GeoJsonPoint localisation;
    private Double capaciteJournaliere;
}
