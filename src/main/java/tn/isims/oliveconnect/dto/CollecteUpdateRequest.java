package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

public record CollecteUpdateRequest(
        @NotNull(message = "La date prevue est obligatoire")
        LocalDate datePrevue,

        @PositiveOrZero(message = "La quantite estimee doit etre positive ou nulle")
        Double quantiteEstimee
) {
}
