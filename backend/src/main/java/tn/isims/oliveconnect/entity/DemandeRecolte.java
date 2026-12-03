package tn.isims.oliveconnect.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "demandes_recolte")
public class DemandeRecolte {

    @Id
    private ObjectId id;

    @Indexed(name = "numeroSuivi_1", unique = true)
    private String numeroSuivi;
    private TypeRecolte type;
    private Instant dateSouhaitee;
    private Double quantiteEstimee;
    private String photoUrl;
    private String remarque;
    private StatutDemande statut;
    private String motifRefus;
    private Instant dateDeclaration;
    private ObjectId agriculteurId;
    private RefVerger verger;
    private ObjectId traiteParId;
}
