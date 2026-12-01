package tn.isims.oliveconnect.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "tournees")
public class Tournee {

    @Id
    private ObjectId id;

    private String code;
    private Instant heureDebut;
    private Instant heureFin;
    private StatutTournee statut;
    private Double quantiteTotale;
    private RefUser chefEquipe;
    private ObjectId planifieParId;
    private RefPressoir pressoir;
    private List<Affectation> affectations;
}
