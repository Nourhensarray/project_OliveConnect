package tn.isims.oliveconnect.dto;

import java.time.Instant;
import java.util.List;

public record PerformanceDashboardResponse(
        Instant dateDebut,
        Instant dateFin,
        boolean donneesScopedParAgriculteur,
        boolean donneesScopedParPressoir,
        long totalCollectesTerminees,
        double totalQuantiteRecolteeKg,
        double rendementMoyenKgParHa,
        double delaiMoyenCollecteHeures,
        double tauxRespectDelaiGlobalPct,
        long totalReceptionsPressoir,
        double tauxRemplissageMoyenPct,
        List<RendementVergerKpi> rendementsParVerger,
        List<DelaiCollecteKpi> delaisParVerger,
        List<TauxRemplissageBenneKpi> remplissageParBenne
) {}
