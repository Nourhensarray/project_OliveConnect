package tn.isims.oliveconnect.service;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;
import tn.isims.oliveconnect.entity.CibleImport;
import tn.isims.oliveconnect.entity.ImportExecution;
import tn.isims.oliveconnect.entity.ParametreImport;
import tn.isims.oliveconnect.entity.RejetImport;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImportServiceTest {
    @Mock MongoTemplate mongo;
    @Mock CurrentUserService currentUser;
    @TempDir Path tempDir;
    private ImportService service;

    @BeforeEach
    void setUp() {
        service = new ImportService(mongo, new ObjectMapper(), currentUser);
        ReflectionTestUtils.setField(service, "configuredDirectory", tempDir.toString());
        ReflectionTestUtils.setField(service, "batchSize", 500);
        ReflectionTestUtils.setField(service, "maxFileBytes", 100_000L);
        ParametreImport param = new ParametreImport(); param.setId(new ObjectId()); param.setEntiteCible(CibleImport.MATURITE);
        when(mongo.findOne(any(Query.class), eq(ParametreImport.class))).thenReturn(param);
        when(mongo.save(any(ImportExecution.class))).thenAnswer(inv -> {
            ImportExecution e = inv.getArgument(0); if (e.getId() == null) e.setId(new ObjectId()); return e;
        });
    }

    @Test
    void lignesInvalidesSontJournaliseesSansArreterLeFichier() throws Exception {
        Files.writeString(tempDir.resolve("MATURITE.json"), "[{\"vergerId\":\"invalide\",\"niveau\":101}]");

        ImportExecution result = service.run(CibleImport.MATURITE, "MATURITE.json");

        assertThat(result.getStatut()).isEqualTo("ECHEC");
        assertThat(result.getNbLignesLues()).isEqualTo(1);
        assertThat(result.getNbRejets()).isEqualTo(1);
        verify(mongo).insert(anyList(), eq(RejetImport.class));
    }

    @Test
    void fichierNonTableauEstJournaliseCommeEchec() throws Exception {
        Files.writeString(tempDir.resolve("MATURITE.json"), "{\"vergerId\":\"abc\"}");

        ImportExecution result = service.run(CibleImport.MATURITE, "MATURITE.json");

        assertThat(result.getStatut()).isEqualTo("ECHEC");
        assertThat(result.getNbLignesLues()).isZero();
        assertThat(result.getNbRejets()).isEqualTo(1);
        verify(mongo).save(any(RejetImport.class));
    }

    @Test
    void fichierJsonIllisibleEstJournaliseSansArreterLeService() throws Exception {
        Files.writeString(tempDir.resolve("MATURITE.json"), "[{invalid json]");
        ImportExecution result = service.run(CibleImport.MATURITE, "MATURITE.json");
        assertThat(result.getStatut()).isEqualTo("ECHEC");
        assertThat(result.getNbRejets()).isEqualTo(1);
        verify(mongo).save(any(RejetImport.class));
    }

    @Test
    void unNomDeFichierNePeutPasSortirDuDossierConfigure() throws Exception {
        ImportExecution result = service.run(CibleImport.MATURITE, "..\\outside.json");
        assertThat(result.getStatut()).isEqualTo("ECHEC");
        assertThat(result.getNbRejets()).isEqualTo(1);
        verify(mongo).save(any(RejetImport.class));
    }
}
