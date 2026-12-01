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
public class Saisie {

    @Field("_id")
    private ObjectId id;

    private Instant dateSaisie;
    private Double quantite;
    private StatutVerger statutVerger;
    private String commentaire;
    private Boolean corrigee;
    private ObjectId saisiParId;
}
