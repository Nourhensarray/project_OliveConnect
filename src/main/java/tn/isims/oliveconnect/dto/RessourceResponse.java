package tn.isims.oliveconnect.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import tn.isims.oliveconnect.entity.EtatRessource;
import tn.isims.oliveconnect.entity.TypeMateriel;
import tn.isims.oliveconnect.entity.TypeRessource;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RessourceResponse(
        String id,
        TypeRessource type,
        String code,
        String libelle,
        EtatRessource etat,
        String nom,
        String prenom,
        String telephone,
        String specialite,
        String immatriculation,
        Double capaciteTraction,
        Double capaciteMax,
        Double chargeActuelle,
        TypeMateriel typeMateriel,
        Integer quantiteStock,
        Integer seuilApprovisionnement
) {
}
