package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tn.isims.oliveconnect.entity.StatutVerger;

public record SaisieRequest(
        @NotNull(message = "La quantite est obligatoire")
        @PositiveOrZero(message = "La quantite doit etre positive ou nulle")
        Double quantite,

        @NotNull(message = "Le statut du verger est obligatoire")
        StatutVerger statutVerger,

        @Size(max = 500, message = "Le commentaire ne doit pas depasser 500 caracteres")
        String commentaire,

        Boolean terminerCollecte
) {
}
