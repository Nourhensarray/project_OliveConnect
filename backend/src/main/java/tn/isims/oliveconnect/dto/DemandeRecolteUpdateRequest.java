package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tn.isims.oliveconnect.entity.TypeRecolte;

import java.time.LocalDate;

public record DemandeRecolteUpdateRequest(
        @NotNull(message = "Le type de recolte est obligatoire")
        TypeRecolte type,

        @NotNull(message = "La date souhaitee est obligatoire")
        LocalDate dateSouhaitee,

        @PositiveOrZero(message = "La quantite estimee doit etre positive ou nulle")
        Double quantiteEstimee,

        @Size(max = 1000, message = "La remarque ne doit pas depasser 1000 caracteres")
        String remarque
) {
}
