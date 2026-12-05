package tn.isims.oliveconnect.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import tn.isims.oliveconnect.exception.BusinessValidationException;

class SupervisionServiceTest {
    @TempDir Path directory;

    @Test
    void statusListeUniquementLesArchivesDeSauvegardeConnues() throws Exception {
        MongoTemplate mongo = org.mockito.Mockito.mock(MongoTemplate.class);
        when(mongo.executeCommand(any(Document.class))).thenReturn(new Document("ok", 1));
        Files.writeString(directory.resolve("oliveconnect-20261204T110000Z-a1b2c3d4.archive.gz"), "demo");
        Files.writeString(directory.resolve("autre-fichier.txt"), "ignore");
        Files.writeString(directory.resolve("oliveconnect-incomplet.archive.gz.partial"), "ignore");
        SupervisionService service = service(mongo, "mongodump");

        var status = service.status();

        assertTrue(status.mongodbAvailable());
        assertTrue(status.backupDirectoryAvailable());
        assertEquals(1, status.backupCount());
        assertEquals("oliveconnect-20261204T110000Z-a1b2c3d4.archive.gz", status.backups().get(0).fileName());
    }

    @Test
    void statutSignaleMongoIndisponibleSansExposerUneException() throws Exception {
        MongoTemplate mongo = org.mockito.Mockito.mock(MongoTemplate.class);
        when(mongo.executeCommand(any(Document.class))).thenThrow(new IllegalStateException("details internes"));
        SupervisionService service = service(mongo, "mongodump");

        var status = service.status();

        assertFalse(status.mongodbAvailable());
        assertTrue(status.backupDirectoryAvailable());
    }

    @Test
    void echecDeMongodumpNettoieLesFichiersTemporaires() throws Exception {
        MongoTemplate mongo = org.mockito.Mockito.mock(MongoTemplate.class);
        SupervisionService service = service(mongo, directory.resolve("outil-absent.exe").toString());

        assertThrows(BusinessValidationException.class, service::createBackup);
        try (var files = Files.list(directory)) { assertEquals(0, files.count()); }
    }

    private SupervisionService service(MongoTemplate mongo, String executable) throws Exception {
        SupervisionService service = new SupervisionService(mongo);
        ReflectionTestUtils.setField(service, "configuredDirectory", directory.toString());
        ReflectionTestUtils.setField(service, "mongodumpExecutable", executable);
        ReflectionTestUtils.setField(service, "mongoUri", "mongodb://localhost:27017/oliveconnect_test");
        ReflectionTestUtils.setField(service, "timeoutSeconds", 2L);
        return service;
    }
}
