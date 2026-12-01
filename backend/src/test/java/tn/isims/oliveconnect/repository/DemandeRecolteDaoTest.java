package tn.isims.oliveconnect.repository;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.test.context.TestPropertySource;
import tn.isims.oliveconnect.entity.DemandeRecolte;
import tn.isims.oliveconnect.entity.Notification;
import tn.isims.oliveconnect.entity.Parcelle;
import tn.isims.oliveconnect.entity.RefVariete;
import tn.isims.oliveconnect.entity.RefVerger;
import tn.isims.oliveconnect.entity.SourceStatutVerger;
import tn.isims.oliveconnect.entity.StatutDemande;
import tn.isims.oliveconnect.entity.StatutVerger;
import tn.isims.oliveconnect.entity.StatutVergerInfo;
import tn.isims.oliveconnect.entity.TypeNotification;
import tn.isims.oliveconnect.entity.TypeOlive;
import tn.isims.oliveconnect.entity.TypeRecolte;
import tn.isims.oliveconnect.entity.Verger;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataMongoTest
@TestPropertySource(properties = {
        "spring.mongodb.uri=mongodb://localhost:27017/oliveconnect_test",
        "spring.data.mongodb.auto-index-creation=false"
})
class DemandeRecolteDaoTest {

    @Autowired
    private DemandeRecolteRepository demandeRecolteRepository;

    @Autowired
    private VergerRepository vergerRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @AfterEach
    void cleanUp() {
        mongoTemplate.remove(new Query(), "demandes_recolte");
        mongoTemplate.remove(new Query(), "vergers");
        mongoTemplate.remove(new Query(), "notifications");
    }

    @Test
    void saveVergerDemandeEtNotification_respectentValidateursStrictsSchema() {
        ObjectId agriculteurId = new ObjectId();
        ObjectId rcId = new ObjectId();
        ObjectId varieteId = new ObjectId();

        Verger verger = Verger.builder()
                .code("VRG-TEST-01")
                .nom("Verger Test Schema")
                .actif(true)
                .agriculteurId(agriculteurId)
                .localisation(new GeoJsonPoint(10.76, 34.74))
                .parcelles(List.of(
                        Parcelle.builder()
                                .code("PAR-TEST-01")
                                .superficie(4.5)
                                .nbArbres(150)
                                .variete(RefVariete.builder()
                                        .id(varieteId)
                                        .code("CHET")
                                        .nom("Chetoui")
                                        .typeOlive(TypeOlive.HUILE)
                                        .build())
                                .build()
                ))
                .superficie(4.5)
                .nbArbres(150)
                .statut(StatutVergerInfo.builder()
                        .valeur(StatutVerger.MATURE)
                        .source(SourceStatutVerger.INITIAL)
                        .campagne("2026-2027")
                        .date(Instant.now())
                        .build())
                .build();

        Verger savedVerger = vergerRepository.save(verger);
        assertThat(savedVerger.getId()).isNotNull();

        DemandeRecolte demande = DemandeRecolte.builder()
                .numeroSuivi("DR-20261201-DAO001")
                .type(TypeRecolte.URGENTE)
                .dateSouhaitee(Instant.now().plusSeconds(86400))
                .quantiteEstimee(1200.0)
                .remarque("Test validateur strict")
                .statut(StatutDemande.SOUMISE)
                .dateDeclaration(Instant.now())
                .agriculteurId(agriculteurId)
                .verger(RefVerger.builder()
                        .id(savedVerger.getId())
                        .code(savedVerger.getCode())
                        .nom(savedVerger.getNom())
                        .build())
                .build();

        DemandeRecolte savedDemande = demandeRecolteRepository.save(demande);
        assertThat(savedDemande.getId()).isNotNull();

        Document rawDoc = mongoTemplate.findOne(
                Query.query(Criteria.where("_id").is(savedDemande.getId())),
                Document.class,
                "demandes_recolte"
        );
        assertThat(rawDoc).isNotNull();
        assertThat(rawDoc.get("agriculteurId")).isInstanceOf(ObjectId.class);
        assertThat(rawDoc.containsKey("motifRefus")).isFalse();
        assertThat(rawDoc.containsKey("traiteParId")).isFalse();
        assertThat(rawDoc.containsKey("photoUrl")).isFalse();

        Notification notif = Notification.builder()
                .destinataireId(rcId)
                .type(TypeNotification.DEMANDE)
                .message("Nouvelle demande DR-20261201-DAO001")
                .dateEnvoi(Instant.now())
                .lue(false)
                .entiteType("demandes_recolte")
                .entiteId(savedDemande.getId())
                .build();

        Notification savedNotif = notificationRepository.save(notif);
        assertThat(savedNotif.getId()).isNotNull();
    }

    @Test
    void saveDemandeDoublonNumeroSuivi_echoueSurIndexUnique() {
        ObjectId agriculteurId = new ObjectId();
        RefVerger refVerger = RefVerger.builder()
                .id(new ObjectId())
                .code("VRG-DUP")
                .nom("Verger Dup")
                .build();

        DemandeRecolte d1 = DemandeRecolte.builder()
                .numeroSuivi("DR-20261201-UNIQUE")
                .type(TypeRecolte.PLANIFIEE)
                .dateSouhaitee(Instant.now().plusSeconds(86400))
                .statut(StatutDemande.SOUMISE)
                .dateDeclaration(Instant.now())
                .agriculteurId(agriculteurId)
                .verger(refVerger)
                .build();
        demandeRecolteRepository.save(d1);

        DemandeRecolte d2 = DemandeRecolte.builder()
                .numeroSuivi("DR-20261201-UNIQUE")
                .type(TypeRecolte.PLANIFIEE)
                .dateSouhaitee(Instant.now().plusSeconds(86400))
                .statut(StatutDemande.SOUMISE)
                .dateDeclaration(Instant.now())
                .agriculteurId(agriculteurId)
                .verger(refVerger)
                .build();

        assertThatThrownBy(() -> demandeRecolteRepository.save(d2))
                .isInstanceOf(DuplicateKeyException.class);
    }
}
