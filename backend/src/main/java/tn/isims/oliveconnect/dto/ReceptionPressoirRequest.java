package tn.isims.oliveconnect.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tn.isims.oliveconnect.entity.QualiteOlive;

public record ReceptionPressoirRequest(
        @NotBlank(message = "La tournee est obligatoire")
        @Pattern(regexp = "^[a-fA-F0-9]{24}$", message = "Identifiant de tournee invalide")
        String tourneeId,

        @NotBlank(message = "La benne est obligatoire")
        @Pattern(regexp = "^[a-fA-F0-9]{24}$", message = "Identifiant de benne invalide")
        String benneId,

        @NotNull(message = "Le poids pese est obligatoire")
        @DecimalMin(value = "0.01", message = "Le poids pese doit etre superieur a zero")
        Double poidsNet,

        @NotNull(message = "La quantite declaree est obligatoire")
        @DecimalMin(value = "0.01", message = "La quantite declaree doit etre superieure a zero")
        Double quantiteChargee,

        @NotNull(message = "La qualite est obligatoire")
        QualiteOlive qualite,

        @DecimalMin(value = "0.0", message = "L'acidite ne peut pas etre negative")
        Double acidite
) {
}
