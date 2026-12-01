package tn.isims.oliveconnect.dto;

public record DelaiCollecteKpi(
        String vergerId,
        String vergerCode,
        String vergerNom,
        long nbCollectesTerminees,
        long nbCollectesATemps,
        double delaiMoyenHeures,
        double delaiMinHeures,
        double delaiMaxHeures,
        double tauxRespectDelaiPct
) {}
