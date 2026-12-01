package tn.isims.oliveconnect.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "ressources")
public class Ressource {

    @Id
    private ObjectId id;

    private TypeRessource type;
    private String code;
    private String libelle;
    private EtatRessource etat;

    @Version
    private Long version;

    // Ouvrier
    private String nom;
    private String prenom;
    private String telephone;
    private String specialite;

    // Tracteur
    private String immatriculation;
    private Double capaciteTraction;

    // Benne
    private Double capaciteMax;
    private Double chargeActuelle;

    // Materiel
    private TypeMateriel typeMateriel;
    private Integer quantiteStock;
    private Integer seuilApprovisionnement;
}
