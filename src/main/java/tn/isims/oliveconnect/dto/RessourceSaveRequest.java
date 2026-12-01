package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.isims.oliveconnect.entity.EtatRessource;
import tn.isims.oliveconnect.entity.TypeMateriel;
import tn.isims.oliveconnect.entity.TypeRessource;

public record RessourceSaveRequest(
        @NotNull(message = "Le type de ressource est obligatoire")
        TypeRessource type,

        @NotBlank(message = "Le code est obligatoire")
        String code,

        @NotBlank(message = "Le libelle est obligatoire")
        String libelle,

        EtatRessource etat,

        // OUVRIER
        String nom,
        String prenom,
        String telephone,
        String specialite,

        // TRACTEUR
        String immatriculation,
        Double capaciteTraction,

        // BENNE
        Double capaciteMax,
        Double chargeActuelle,

        // MATERIEL
        TypeMateriel typeMateriel,
        Integer quantiteStock,
        Integer seuilApprovisionnement
) {
}
