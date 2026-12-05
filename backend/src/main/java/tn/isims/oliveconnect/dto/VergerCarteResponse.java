package tn.isims.oliveconnect.dto;

import java.time.Instant;
import java.util.List;

public record VergerCarteResponse(
        String id, String code, String nom, Boolean actif, String agriculteurId,
        LocalisationDto localisation, List<String> varietes, Double superficie,
        Integer nbArbres, StatutVergerDto statut, Double rendementEstime,
        Double niveauMaturite, Instant dateReleveMaturite
) {}
