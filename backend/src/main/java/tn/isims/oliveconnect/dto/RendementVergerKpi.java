package tn.isims.oliveconnect.dto;

public record RendementVergerKpi(
        String vergerId,
        String vergerCode,
        String vergerNom,
        double superficieHa,
        int nbArbres,
        double quantiteEstimeeKg,
        double quantiteRecolteeKg,
        double rendementKgParHa,
        double rendementKgParArbre,
        double tauxRealisationPct,
        long nbCollectes
) {}
