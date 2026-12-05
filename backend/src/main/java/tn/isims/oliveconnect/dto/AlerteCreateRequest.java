package tn.isims.oliveconnect.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.isims.oliveconnect.entity.TypeAlerte;

public record AlerteCreateRequest(
        @NotBlank(message = "Le verger est obligatoire")
        String vergerId,

        @NotBlank(message = "L'identifiant local de demande est obligatoire")
        @Size(max = 80)
        String clientRequestId,

        @NotNull(message = "Le type d'alerte est obligatoire")
        TypeAlerte type,

        @Size(max = 1000, message = "La description ne doit pas depasser 1000 caracteres")
        String description,

        @Valid
        LocalisationDto position,

        String photoUrl,

        Boolean urgente
) {
}
