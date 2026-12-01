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
import tn.isims.oliveconnect.entity.Parcelle;
import tn.isims.oliveconnect.entity.RefVariete;
import tn.isims.oliveconnect.entity.SourceStatutVerger;
import tn.isims.oliveconnect.entity.StatutVerger;
import tn.isims.oliveconnect.entity.StatutVergerInfo;
import tn.isims.oliveconnect.entity.TypeOlive;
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
class VergerDaoTest {

    @Autowired
    private VergerRepository vergerRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @AfterEach
    void cleanUp() {
        mongoTemplate.remove(new Query(), "vergers");
    }

    @Test
    void saveEtRecherchesVerger_respectentSchemaEtFiltres() {
        ObjectId agriculteurId = new ObjectId();
        ObjectId autreAgriculteurId = new ObjectId();

        Verger actif = buildVerger("VRG-DAO-01", "PAR-DAO-01", agriculteurId, true);
        Verger inactif = buildVerger("VRG-DAO-02", "PAR-DAO-02", agriculteurId, false);
        Verger autre = buildVerger("VRG-DAO-03", "PAR-DAO-03", autreAgriculteurId, true);

        Verger savedActif = vergerRepository.save(actif);
        vergerRepository.save(inactif);
        vergerRepository.save(autre);

        Document raw = mongoTemplate.findOne(
                Query.query(Criteria.where("_id").is(savedActif.getId())),
                Document.class,
                "vergers"
        );
        assertThat(raw).isNotNull();
        assertThat(raw.get("agriculteurId")).isInstanceOf(ObjectId.class);
        Document loc = raw.get("localisation", Document.class);
        assertThat(loc).isNotNull();
        assertThat(loc.getString("type")).isEqualTo("Point");

        assertThat(vergerRepository.findByAgriculteurIdAndActifTrue(agriculteurId))
                .extracting(Verger::getCode)
                .containsExactly("VRG-DAO-01");

        assertThat(vergerRepository.findByAgriculteurId(agriculteurId))
                .extracting(Verger::getCode)
                .containsExactlyInAnyOrder("VRG-DAO-01", "VRG-DAO-02");

        assertThat(vergerRepository.existsByCode("VRG-DAO-01")).isTrue();
        assertThat(vergerRepository.existsByCodeAndIdNot("VRG-DAO-01", savedActif.getId())).isFalse();
        assertThat(vergerRepository.findByIdAndAgriculteurId(savedActif.getId(), agriculteurId)).isPresent();
        assertThat(vergerRepository.findByIdAndAgriculteurId(savedActif.getId(), autreAgriculteurId)).isEmpty();
    }

    @Test
    void saveVergerDoublonCode_echoueSurIndexUnique() {
        ObjectId agriculteurId = new ObjectId();
        vergerRepository.save(buildVerger("VRG-UNIQUE", "PAR-U-1", agriculteurId, true));

        Verger doublon = buildVerger("VRG-UNIQUE", "PAR-U-2", agriculteurId, true);
        assertThatThrownBy(() -> vergerRepository.save(doublon))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void saveVergerDoublonCodeParcelle_echoueSurIndexUnique() {
        ObjectId agriculteurId = new ObjectId();
        vergerRepository.save(buildVerger("VRG-P-1", "PAR-UNIQUE", agriculteurId, true));

        Verger doublonParcelle = buildVerger("VRG-P-2", "PAR-UNIQUE", agriculteurId, true);
        assertThatThrownBy(() -> vergerRepository.save(doublonParcelle))
                .isInstanceOf(DuplicateKeyException.class);
    }

    private Verger buildVerger(String code, String parcelleCode, ObjectId agriculteurId, boolean actif) {
        return Verger.builder()
                .code(code)
                .nom("Verger " + code)
                .actif(actif)
                .agriculteurId(agriculteurId)
                .localisation(new GeoJsonPoint(10.76, 34.74))
                .parcelles(List.of(
                        Parcelle.builder()
                                .code(parcelleCode)
                                .superficie(3.5)
                                .nbArbres(120)
                                .variete(RefVariete.builder()
                                        .id(new ObjectId())
                                        .code("CHET")
                                        .nom("Chetoui")
                                        .typeOlive(TypeOlive.HUILE)
                                        .build())
                                .build()
                ))
                .superficie(3.5)
                .nbArbres(120)
                .statut(StatutVergerInfo.builder()
                        .valeur(StatutVerger.NON_MUR)
                        .source(SourceStatutVerger.INITIAL)
                        .campagne("2026-2027")
                        .date(Instant.now())
                        .build())
                .build();
    }
}
