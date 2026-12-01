package tn.isims.oliveconnect.dto;

public record TauxRemplissageBenneKpi(
        String benneId,
        String benneCode,
        double capaciteMaxKg,
        long nbReceptions,
        double poidsNetTotalKg,
        double tauxRemplissageMoyenPct
) {}
