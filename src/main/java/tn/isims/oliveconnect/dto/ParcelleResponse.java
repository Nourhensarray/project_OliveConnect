package tn.isims.oliveconnect.dto;

public record ParcelleResponse(
        String code,
        Double superficie,
        Integer nbArbres,
        RefVarieteDto variete
) {
}
