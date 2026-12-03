package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ValiderDemandeInscriptionRequest(
        @NotBlank(message = "Le mot de passe initial est obligatoire")
        @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères")
        String motDePasseInitial
) {}
