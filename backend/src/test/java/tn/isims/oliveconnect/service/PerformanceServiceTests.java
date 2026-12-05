package tn.isims.oliveconnect.service;

import java.time.Instant;
import java.util.List;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.query.Query;

import tn.isims.oliveconnect.dto.PerformanceDashboardResponse;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.SourceStatutVerger;
import tn.isims.oliveconnect.entity.StatutVerger;
import tn.isims.oliveconnect.entity.StatutVergerInfo;
import tn.isims.oliveconnect.entity.User;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.repository.IndicateurRepository;
import tn.isims.oliveconnect.repository.VergerRepository;
import tn.isims.oliveconnect.security.CustomUserDetails;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PerformanceServiceTests {

    @Mock
    private MongoTemplate mongoTemplate;
    @Mock
    private VergerRepository vergerRepository;
    @Mock
    private IndicateurRepository indicateurRepository;

    private PerformanceService performanceService;

    @BeforeEach
    void setUp() {
        performanceService = new PerformanceService(mongoTemplate, vergerRepository, indicateurRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getPerformancesAggregatesRendementDelaisAndRemplissage() {
        ObjectId vergerId = new ObjectId("65b000000000000000000010");
        ObjectId benneId = new ObjectId("65b000000000000000000020");

        User admin = new User("Admin", "Boss", "admin@oliveconnect.tn", "hash", Role.ADMINISTRATEUR);
        admin.setId("65b000000000000000000001");
        admin.setActif(true);

        Verger verger = Verger.builder()
                .id(vergerId)
                .code("VRG-01")
                .nom("Verger Nord")
                .actif(true)
                .agriculteurId(new ObjectId("65b000000000000000000002"))
                .superficie(10.0)
                .nbArbres(250)
                .statut(StatutVergerInfo.builder()
                        .valeur(StatutVerger.MATURE)
                        .source(SourceStatutVerger.INITIAL)
                        .campagne("2026-2027")
                        .date(Instant.now())
                        .build())
                .localisation(new GeoJsonPoint(10.76, 34.74))
                .parcelles(List.of())
                .build();

        when(vergerRepository.findAll()).thenReturn(List.of(verger));

        Document rendementDoc = new Document()
                .append("_id", vergerId)
                .append("vergerCode", "VRG-01")
                .append("vergerNom", "Verger Nord")
                .append("totalRecolteKg", 15000.0)
                .append("totalEstimeKg", 14000.0)
                .append("nbCollectes", 2L);

        Document delaiDoc = new Document()
                .append("_id", vergerId)
                .append("vergerCode", "VRG-01")
                .append("vergerNom", "Verger Nord")
                .append("nbCollectesTerminees", 2L)
                .append("nbCollectesATemps", 1L)
                .append("delaiMoyenHeures", 1.5)
                .append("delaiMinHeures", -1.0)
                .append("delaiMaxHeures", 4.0);

        Document benneDoc = new Document()
                .append("_id", benneId)
                .append("benneCode", "BNE-01")
                .append("capaciteMaxKg", 6000.0)
                .append("capaciteTotaleKg", 12000.0)
                .append("nbReceptions", 2L)
                .append("poidsNetTotalKg", 10200.0)
                .append("tauxRemplissageMoyen", 0.875);
        Document benneDoc2 = new Document()
                .append("_id", new ObjectId("65b000000000000000000021"))
                .append("benneCode", "BNE-02")
                .append("capaciteMaxKg", 8000.0)
                .append("capaciteTotaleKg", 8000.0)
                .append("nbReceptions", 1L)
                .append("poidsNetTotalKg", 6400.0)
                .append("tauxRemplissageMoyen", 0.80);

        AggregationResults<Document> rendementRes = new AggregationResults<>(List.of(rendementDoc), new Document());
        AggregationResults<Document> delaiRes = new AggregationResults<>(List.of(delaiDoc), new Document());
        AggregationResults<Document> benneRes = new AggregationResults<>(List.of(benneDoc, benneDoc2), new Document());

        when(mongoTemplate.aggregate(any(Aggregation.class), eq("collectes"), eq(Document.class)))
                .thenAnswer(inv -> {
                    Aggregation agg = inv.getArgument(0);
                    Document pipelineDoc = agg.toDocument("collectes", Aggregation.DEFAULT_CONTEXT);
                    String json = pipelineDoc.toJson();
                    assertFalse(json.isEmpty());
                    return agg.toString().contains("delaiHeures") ? delaiRes : rendementRes;
                });
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("receptions_pressoir"), eq(Document.class)))
                .thenAnswer(inv -> {
                    Aggregation agg = inv.getArgument(0);
                    Document pipelineDoc = agg.toDocument("receptions_pressoir", Aggregation.DEFAULT_CONTEXT);
                    String json = pipelineDoc.toJson();
                    assertTrue(json.contains("capaciteMax"));
                    assertTrue(json.contains("poidsNet"));
                    assertTrue(json.contains("$sum"));
                    return benneRes;
                });

        PerformanceDashboardResponse response = performanceService.getPerformances(
                new CustomUserDetails(admin, Role.ADMINISTRATEUR.getDefaultDroits()),
                null, null);

        assertFalse(response.donneesScopedParAgriculteur());
        assertFalse(response.donneesScopedParPressoir());
        assertEquals(2L, response.totalCollectesTerminees());
        assertEquals(15000.0, response.totalQuantiteRecolteeKg());
        assertEquals(1500.0, response.rendementMoyenKgParHa());
        assertEquals(1.5, response.delaiMoyenCollecteHeures());
        assertEquals(50.0, response.tauxRespectDelaiGlobalPct());
        assertEquals(85.0, response.tauxRemplissageMoyenPct());

        assertEquals(1, response.rendementsParVerger().size());
        assertEquals(60.0, response.rendementsParVerger().get(0).rendementKgParArbre());
        assertEquals(1, response.delaisParVerger().size());
        assertEquals(2, response.remplissageParBenne().size());
        assertEquals(87.5, response.remplissageParBenne().get(0).tauxRemplissageMoyenPct());
        assertEquals(80.0, response.remplissageParBenne().get(1).tauxRemplissageMoyenPct());
    }

    @Test
    void getPerformancesLimiteLesCollectesEtReceptionsAuPressoirAffecte() {
        ObjectId pressoirId = new ObjectId("65b000000000000000000030");
        ObjectId tourneeId = new ObjectId("65b000000000000000000031");
        User responsable = new User("Pressoir", "Responsable", "rp@oliveconnect.tn", "hash", Role.RESPONSABLE_PRESSOIR);
        responsable.setId("65b000000000000000000032");
        responsable.setPressoirId(pressoirId);
        responsable.setActif(true);

        when(mongoTemplate.find(any(Query.class), eq(Document.class), eq("tournees")))
                .thenReturn(List.of(new Document("_id", tourneeId)));
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("collectes"), eq(Document.class)))
                .thenReturn(new AggregationResults<>(List.of(), new Document()));
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("receptions_pressoir"), eq(Document.class)))
                .thenAnswer(invocation -> {
                    Aggregation aggregation = invocation.getArgument(0);
                    String pipeline = aggregation.toDocument("receptions_pressoir", Aggregation.DEFAULT_CONTEXT).toJson();
                    assertTrue(pipeline.contains(pressoirId.toHexString()));
                    return new AggregationResults<>(List.of(), new Document());
                });
        when(vergerRepository.findAll()).thenReturn(List.of());

        PerformanceDashboardResponse response = performanceService.getPerformances(
                new CustomUserDetails(responsable, Role.RESPONSABLE_PRESSOIR.getDefaultDroits()), null, null);

        assertFalse(response.donneesScopedParAgriculteur());
        assertTrue(response.donneesScopedParPressoir());
        verify(mongoTemplate).find(any(Query.class), eq(Document.class), eq("tournees"));
    }
}
