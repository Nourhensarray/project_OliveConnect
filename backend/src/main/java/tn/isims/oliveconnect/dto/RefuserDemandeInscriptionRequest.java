package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.NotBlank;

public record RefuserDemandeInscriptionRequest(
        @NotBlank(message = "Le motif du refus est obligatoire")
        String motifRefus
) {}
