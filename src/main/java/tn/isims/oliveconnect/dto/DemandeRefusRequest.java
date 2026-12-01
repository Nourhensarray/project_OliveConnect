package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DemandeRefusRequest(
        @NotBlank(message = "Le motif de refus est obligatoire")
        @Size(max = 500, message = "Le motif de refus ne doit pas depasser 500 caracteres")
        String motifRefus
) {
}
