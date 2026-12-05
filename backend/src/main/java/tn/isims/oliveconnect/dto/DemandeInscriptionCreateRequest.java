package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DemandeInscriptionCreateRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(max = 40) String telephone,
        @NotBlank @Size(max = 300) String adresseVerger
) {}
