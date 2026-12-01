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
@Document(collection = "collectes")
public class Collecte {

    @Id
    private ObjectId id;

    private Instant datePrevue;
    private Instant dateReelle;
    private Integer ordrePassage;
    private Boolean urgente;
    private Double quantiteEstimee;
    private Double quantiteRecoltee;
    private StatutCollecte statut;
    private ObjectId agriculteurId;
    private RefVerger verger;
    private ObjectId demandeId;
    private ObjectId alerteId;
    private ObjectId tourneeId;
    private List<Saisie> saisies;
}
