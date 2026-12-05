package tn.isims.oliveconnect.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.ArithmeticOperators;
import org.springframework.data.mongodb.core.aggregation.ComparisonOperators;
import org.springframework.data.mongodb.core.aggregation.ConditionalOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import tn.isims.oliveconnect.dto.DelaiCollecteKpi;
import tn.isims.oliveconnect.dto.PerformanceDashboardResponse;
import tn.isims.oliveconnect.dto.RendementVergerKpi;
import tn.isims.oliveconnect.dto.TauxRemplissageBenneKpi;
import tn.isims.oliveconnect.entity.Indicateur;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.repository.IndicateurRepository;
import tn.isims.oliveconnect.repository.VergerRepository;
import tn.isims.oliveconnect.security.CustomUserDetails;

@Service
public class PerformanceService {

    private final MongoTemplate mongoTemplate;
    private final VergerRepository vergerRepository;
    private final IndicateurRepository indicateurRepository;

    public PerformanceService(
            MongoTemplate mongoTemplate,
            VergerRepository vergerRepository,
            IndicateurRepository indicateurRepository) {
        this.mongoTemplate = mongoTemplate;
        this.vergerRepository = vergerRepository;
        this.indicateurRepository = indicateurRepository;
    }

    public PerformanceDashboardResponse getPerformances(
            CustomUserDetails userDetails,
            Instant dateDebut,
            Instant dateFin) {

        Instant effectiveEnd = dateFin != null ? dateFin : Instant.now().plus(1, ChronoUnit.DAYS);
        Instant effectiveStart = dateDebut != null ? dateDebut : Instant.now().minus(365, ChronoUnit.DAYS);

        boolean scopedByFarmer = !userDetails.getDroits().contains("CONSULTER_TOUS_VERGERS")
                && userDetails.getDroits().contains("CONSULTER_SES_VERGERS");
        String farmerScopeId = scopedByFarmer ? userDetails.getUser().getId() : null;
        boolean scopedByPressoir = userDetails.getUser().getRole() == tn.isims.oliveconnect.entity.Role.RESPONSABLE_PRESSOIR;
        ObjectId pressoirScopeId = scopedByPressoir ? userDetails.getUser().getPressoirId() : null;
        List<ObjectId> tourneeScopeIds = scopedByPressoir
                ? findTourneeIdsForPressoir(pressoirScopeId)
                : null;

        List<RendementVergerKpi> rendements = aggregateRendementParVerger(
                effectiveStart, effectiveEnd, farmerScopeId, tourneeScopeIds);
        List<DelaiCollecteKpi> delais = aggregateDelaisCollecte(
                effectiveStart, effectiveEnd, farmerScopeId, tourneeScopeIds);
        List<TauxRemplissageBenneKpi> remplissages = aggregateTauxRemplissageBennes(
                effectiveStart, effectiveEnd, pressoirScopeId);

        long totalCollectes = rendements.stream().mapToLong(RendementVergerKpi::nbCollectes).sum();
        double totalRecolte = rendements.stream().mapToDouble(RendementVergerKpi::quantiteRecolteeKg).sum();
        double totalSuperficie = rendements.stream().mapToDouble(RendementVergerKpi::superficieHa).sum();
        double rendementMoyen = totalSuperficie > 0 ? round2(totalRecolte / totalSuperficie) : 0.0;

        long totalDelaiCollectes = delais.stream().mapToLong(DelaiCollecteKpi::nbCollectesTerminees).sum();
        long totalATemps = delais.stream().mapToLong(DelaiCollecteKpi::nbCollectesATemps).sum();
        double delaiMoyenGlobal = totalDelaiCollectes > 0
                ? round2(delais.stream()
                        .mapToDouble(d -> d.delaiMoyenHeures() * d.nbCollectesTerminees())
                        .sum() / totalDelaiCollectes)
                : 0.0;
        double tauxRespectGlobal = totalDelaiCollectes > 0
                ? round2((totalATemps * 100.0) / totalDelaiCollectes)
                : 0.0;

        long totalReceptions = remplissages.stream().mapToLong(TauxRemplissageBenneKpi::nbReceptions).sum();
        double tauxRemplissageGlobal = remplissages.stream().mapToLong(TauxRemplissageBenneKpi::nbReceptions).sum() > 0
                ? round2(remplissages.stream().mapToDouble(kpi -> kpi.tauxRemplissageMoyenPct() * kpi.nbReceptions()).sum()
                        / remplissages.stream().mapToLong(TauxRemplissageBenneKpi::nbReceptions).sum())
                : 0.0;

        return new PerformanceDashboardResponse(
                effectiveStart,
                effectiveEnd,
                scopedByFarmer,
                scopedByPressoir,
                totalCollectes,
                round2(totalRecolte),
                rendementMoyen,
                delaiMoyenGlobal,
                tauxRespectGlobal,
                totalReceptions,
                tauxRemplissageGlobal,
                rendements,
                delais,
                remplissages
        );
    }

    public int recalculerEtSauvegarderIndicateurs(
            CustomUserDetails userDetails,
            Instant dateDebut,
            Instant dateFin) {
        PerformanceDashboardResponse snapshot = getPerformances(userDetails, dateDebut, dateFin);
        Instant now = Instant.now();
        List<Indicateur> indicateurs = new ArrayList<>();

        for (RendementVergerKpi r : snapshot.rendementsParVerger()) {
            if (isValidObjectId(r.vergerId())) {
                Indicateur ind = new Indicateur();
                ind.setType("RENDEMENT_VERGER");
                ind.setSomme(r.quantiteRecolteeKg());
                ind.setNb((int) Math.min(Integer.MAX_VALUE, r.nbCollectes()));
                ind.setPeriodeDebut(snapshot.dateDebut());
                ind.setPeriodeFin(snapshot.dateFin());
                ind.setDateCalcul(now);
                ind.setVergerId(r.vergerId());
                indicateurs.add(ind);
            }
        }

        for (DelaiCollecteKpi d : snapshot.delaisParVerger()) {
            if (isValidObjectId(d.vergerId())) {
                Indicateur ind = new Indicateur();
                ind.setType("DELAI_COLLECTE");
                ind.setSomme(round2(d.delaiMoyenHeures() * d.nbCollectesTerminees()));
                ind.setNb((int) Math.max(1, d.nbCollectesTerminees()));
                ind.setPeriodeDebut(snapshot.dateDebut());
                ind.setPeriodeFin(snapshot.dateFin());
                ind.setDateCalcul(now);
                ind.setVergerId(d.vergerId());
                indicateurs.add(ind);
            }
        }

        if (!indicateurs.isEmpty()) {
            indicateurRepository.saveAll(indicateurs);
        }
        return indicateurs.size();
    }

    private List<RendementVergerKpi> aggregateRendementParVerger(
            Instant dateDebut,
            Instant dateFin,
            String farmerScopeId,
            List<ObjectId> tourneeScopeIds) {

        Criteria criteria = buildCollecteCriteria(dateDebut, dateFin, farmerScopeId, tourneeScopeIds);

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(criteria),
                Aggregation.group("verger._id")
                        .first("verger.code").as("vergerCode")
                        .first("verger.nom").as("vergerNom")
                        .sum("quantiteRecoltee").as("totalRecolteKg")
                        .sum("quantiteEstimee").as("totalEstimeKg")
                        .count().as("nbCollectes"),
                Aggregation.sort(Sort.Direction.DESC, "totalRecolteKg")
        );

        AggregationResults<Document> results =
                mongoTemplate.aggregate(aggregation, "collectes", Document.class);

        Map<String, Verger> vergerMap = vergerRepository.findAll().stream()
                .filter(v -> v.getId() != null)
                .collect(Collectors.toMap(v -> v.getId().toHexString(), v -> v, (a, b) -> a));

        List<RendementVergerKpi> list = new ArrayList<>();
        for (Document doc : results.getMappedResults()) {
            String vergerId = extractId(doc.get("_id"));
            Verger v = vergerMap.get(vergerId);
            double superficie = v != null ? v.getSuperficie() : 0.0;
            int nbArbres = v != null ? v.getNbArbres() : 0;

            double totalRecolte = toDouble(doc.get("totalRecolteKg"));
            double totalEstime = toDouble(doc.get("totalEstimeKg"));
            long nbCollectes = toLong(doc.get("nbCollectes"));

            double kgParHa = superficie > 0 ? round2(totalRecolte / superficie) : 0.0;
            double kgParArbre = nbArbres > 0 ? round2(totalRecolte / nbArbres) : 0.0;
            double tauxRealisation = totalEstime > 0 ? round2((totalRecolte * 100.0) / totalEstime) : 0.0;

            list.add(new RendementVergerKpi(
                    vergerId,
                    doc.getString("vergerCode"),
                    doc.getString("vergerNom"),
                    superficie,
                    nbArbres,
                    round2(totalEstime),
                    round2(totalRecolte),
                    kgParHa,
                    kgParArbre,
                    tauxRealisation,
                    nbCollectes
            ));
        }
        return list;
    }

    private List<DelaiCollecteKpi> aggregateDelaisCollecte(
            Instant dateDebut,
            Instant dateFin,
            String farmerScopeId,
            List<ObjectId> tourneeScopeIds) {

        Criteria criteria = buildCollecteCriteria(dateDebut, dateFin, farmerScopeId, tourneeScopeIds)
                .and("dateReelle").ne(null);

        AggregationOperation projectOp = Aggregation.project()
                .and("verger._id").as("vergerId")
                .and("verger.code").as("vergerCode")
                .and("verger.nom").as("vergerNom")
                .and(ArithmeticOperators.Divide.valueOf(
                        ArithmeticOperators.Subtract.valueOf("dateReelle").subtract("datePrevue"))
                        .divideBy(3600000.0))
                .as("delaiHeures")
                .and(ConditionalOperators.when(
                        ComparisonOperators.Lte.valueOf("dateReelle").lessThanEqualTo("datePrevue"))
                        .then(1)
                        .otherwise(0))
                .as("aTemps");

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(criteria),
                projectOp,
                Aggregation.group("vergerId")
                        .first("vergerCode").as("vergerCode")
                        .first("vergerNom").as("vergerNom")
                        .count().as("nbCollectesTerminees")
                        .sum("aTemps").as("nbCollectesATemps")
                        .avg("delaiHeures").as("delaiMoyenHeures")
                        .min("delaiHeures").as("delaiMinHeures")
                        .max("delaiHeures").as("delaiMaxHeures"),
                Aggregation.sort(Sort.Direction.ASC, "delaiMoyenHeures")
        );

        AggregationResults<Document> results =
                mongoTemplate.aggregate(aggregation, "collectes", Document.class);

        List<DelaiCollecteKpi> list = new ArrayList<>();
        for (Document doc : results.getMappedResults()) {
            long total = toLong(doc.get("nbCollectesTerminees"));
            long aTemps = toLong(doc.get("nbCollectesATemps"));
            double tauxRespect = total > 0 ? round2((aTemps * 100.0) / total) : 0.0;

            list.add(new DelaiCollecteKpi(
                    extractId(doc.get("_id")),
                    doc.getString("vergerCode"),
                    doc.getString("vergerNom"),
                    total,
                    aTemps,
                    round2(toDouble(doc.get("delaiMoyenHeures"))),
                    round2(toDouble(doc.get("delaiMinHeures"))),
                    round2(toDouble(doc.get("delaiMaxHeures"))),
                    tauxRespect
            ));
        }
        return list;
    }

    private List<TauxRemplissageBenneKpi> aggregateTauxRemplissageBennes(
            Instant dateDebut,
            Instant dateFin,
            ObjectId pressoirScopeId) {

        Criteria criteria = Criteria.where("dateReception")
                .gte(Date.from(dateDebut))
                .lte(Date.from(dateFin))
                .and("benne._id").ne(null)
                .and("benne.capaciteMax").gt(0)
                .and("tauxRemplissage").ne(null);
        if (pressoirScopeId != null) {
            criteria = criteria.and("pressoir._id").is(pressoirScopeId);
        }

        AggregationOperation projectOp = Aggregation.project()
                .and("benne._id").as("benneId")
                .and("benne.code").as("benneCode")
                .and("benne.capaciteMax").as("capaciteMax")
                .and("poidsNet").as("poidsNet")
                .and("tauxRemplissage").as("tauxRemplissage");

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(criteria),
                projectOp,
                Aggregation.group("benneId")
                        .first("benneCode").as("benneCode")
                        .first("capaciteMax").as("capaciteMaxKg")
                        .sum("capaciteMax").as("capaciteTotaleKg")
                        .count().as("nbReceptions")
                        .sum("poidsNet").as("poidsNetTotalKg")
                        .avg("tauxRemplissage").as("tauxRemplissageMoyen"),
                Aggregation.sort(Sort.Direction.DESC, "poidsNetTotalKg")
        );

        AggregationResults<Document> results =
                mongoTemplate.aggregate(aggregation, "receptions_pressoir", Document.class);

        List<TauxRemplissageBenneKpi> list = new ArrayList<>();
        for (Document doc : results.getMappedResults()) {
            double capaciteTotale = toDouble(doc.get("capaciteTotaleKg"));
            double poidsNetTotal = toDouble(doc.get("poidsNetTotalKg"));
            double tauxRemplissage = toDouble(doc.get("tauxRemplissageMoyen")) * 100.0;
            list.add(new TauxRemplissageBenneKpi(
                    extractId(doc.get("_id")),
                    doc.getString("benneCode"),
                    round2(toDouble(doc.get("capaciteMaxKg"))),
                    round2(capaciteTotale),
                    toLong(doc.get("nbReceptions")),
                    round2(poidsNetTotal),
                    tauxRemplissage
            ));
        }
        list.sort((a, b) -> Double.compare(b.tauxRemplissageMoyenPct(), a.tauxRemplissageMoyenPct()));
        return list;
    }

    private Criteria buildCollecteCriteria(
            Instant dateDebut,
            Instant dateFin,
            String farmerScopeId,
            List<ObjectId> tourneeScopeIds) {
        Criteria criteria = Criteria.where("statut").is("TERMINEE")
                .and("datePrevue").gte(Date.from(dateDebut)).lte(Date.from(dateFin));
        if (farmerScopeId != null && !farmerScopeId.isBlank()) {
            criteria = criteria.and("agriculteurId").is(
                    isValidObjectId(farmerScopeId) ? new ObjectId(farmerScopeId) : farmerScopeId);
        }
        if (tourneeScopeIds != null) {
            criteria = criteria.and("tourneeId").in(tourneeScopeIds);
        }
        return criteria;
    }

    private List<ObjectId> findTourneeIdsForPressoir(ObjectId pressoirId) {
        if (pressoirId == null) {
            return List.of();
        }
        Query query = Query.query(Criteria.where("pressoir._id").is(pressoirId));
        return mongoTemplate.find(query, Document.class, "tournees").stream()
                .map(document -> document.get("_id"))
                .filter(ObjectId.class::isInstance)
                .map(ObjectId.class::cast)
                .toList();
    }

    private static boolean isValidObjectId(String value) {
        return value != null && ObjectId.isValid(value);
    }

    private static String extractId(Object id) {
        if (id instanceof ObjectId oid) {
            return oid.toHexString();
        }
        return id != null ? id.toString() : "";
    }

    private static double toDouble(Object value) {
        return value instanceof Number n ? n.doubleValue() : 0.0;
    }

    private static long toLong(Object value) {
        return value instanceof Number n ? n.longValue() : 0L;
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
