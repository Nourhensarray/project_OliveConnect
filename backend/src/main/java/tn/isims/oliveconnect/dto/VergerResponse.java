package tn.isims.oliveconnect.dto;

public record VergerResponse(
        String id,
        String code,
        String nom,
        boolean actif,
        String agriculteurId,
        String agriculteurNom,
        String region,
        double superficie,
        int nbArbres,
        String varietePrincipale,
        String statutMaturite
) {}
