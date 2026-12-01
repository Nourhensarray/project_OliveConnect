package tn.isims.oliveconnect.dto;

public record VergerOptionResponse(
        String id,
        String code,
        String nom,
        Double superficie,
        Integer nbArbres
) {
}
