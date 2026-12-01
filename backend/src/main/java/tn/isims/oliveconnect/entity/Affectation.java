package tn.isims.oliveconnect.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Affectation {

    @Field("_id")
    private ObjectId id;
    private RefRessource ressource;
    private Instant dateDebut;
    private Instant dateFin;
    private Integer quantite;
    private ObjectId affecteParId;
}
