package tn.isims.oliveconnect.dto;

import java.time.LocalDate;

public record DemandeValidationRequest(
        LocalDate datePrevue
) {
}
