package tn.isims.oliveconnect.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import org.bson.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.dto.SupervisionResponse;
import tn.isims.oliveconnect.exception.BusinessValidationException;

@Service
public class SupervisionService {
    private static final Pattern BACKUP_NAME = Pattern.compile("oliveconnect-[0-9]{8}T[0-9]{6}Z-[a-f0-9]{8}\\.archive\\.gz");
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    private final MongoTemplate mongo;
    @Value("${app.backup.directory:./data/backups}") private String configuredDirectory;
    @Value("${app.backup.mongodump-executable:mongodump}") private String mongodumpExecutable;
    @Value("${spring.mongodb.uri:mongodb://localhost:27017/oliveconnect}") private String mongoUri;
    @Value("${app.backup.timeout-seconds:300}") private long timeoutSeconds;

    public SupervisionService(MongoTemplate mongo) { this.mongo = mongo; }

    public SupervisionResponse status() {
        boolean mongoAvailable;
        try {
            mongo.executeCommand(new Document("ping", 1));
            mongoAvailable = true;
        } catch (RuntimeException e) {
            mongoAvailable = false;
        }

        List<SupervisionResponse.BackupInfo> backups;
        long freeBytes = 0;
        boolean directoryAvailable = false;
        try {
            Path directory = backupDirectory();
            Files.createDirectories(directory);
            directoryAvailable = Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS);
            freeBytes = Files.getFileStore(directory).getUsableSpace();
            backups = listBackups(directory);
        } catch (IOException | RuntimeException e) {
            backups = List.of();
        }
        return new SupervisionResponse(Instant.now(), mongoAvailable, directoryAvailable, backups.size(), freeBytes, backups);
    }

    public SupervisionResponse.BackupInfo createBackup() {
        Path directory;
        try {
            directory = backupDirectory();
            Files.createDirectories(directory);
            if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(directory))
                throw new IOException("Le dossier de sauvegarde n'est pas un dossier sûr");
        } catch (IOException | RuntimeException e) {
            throw new BusinessValidationException("Le dossier de sauvegarde configuré est indisponible");
        }

        String token = UUID.randomUUID().toString().substring(0, 8);
        String name = "oliveconnect-" + FILE_DATE.format(Instant.now()) + "-" + token + ".archive.gz";
        Path archive = directory.resolve(name + ".partial").normalize();
        Path config = null;
        Process process = null;
        try {
            if (!archive.getParent().equals(directory)) throw new IOException("Chemin de sauvegarde invalide");
            config = Files.createTempFile(directory, ".mongodump-", ".yml");
            Files.writeString(config, "uri: \"" + yamlDoubleQuoted(mongoUri) + "\"\n", StandardCharsets.UTF_8);
            process = new ProcessBuilder(mongodumpExecutable, "--config", config.toString(), "--archive=" + archive, "--gzip", "--quiet")
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            if (!process.waitFor(Math.max(1, timeoutSeconds), TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IOException("Délai de sauvegarde dépassé");
            }
            if (process.exitValue() != 0 || !Files.isRegularFile(archive) || Files.size(archive) == 0)
                throw new IOException("mongodump a échoué");

            Path finalPath = directory.resolve(name);
            try { Files.move(archive, finalPath, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(archive, finalPath); }
            return info(finalPath);
        } catch (IOException e) {
            throw new BusinessValidationException("La sauvegarde a échoué. Vérifie mongodump et la configuration du dossier.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessValidationException("La sauvegarde a été interrompue");
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
            try { Files.deleteIfExists(archive); } catch (IOException ignored) { }
            if (config != null) try { Files.deleteIfExists(config); } catch (IOException ignored) { }
        }
    }

    private Path backupDirectory() {
        return Path.of(configuredDirectory).toAbsolutePath().normalize();
    }

    private List<SupervisionResponse.BackupInfo> listBackups(Path directory) throws IOException {
        try (var paths = Files.list(directory)) {
            return paths.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
                    .filter(p -> BACKUP_NAME.matcher(p.getFileName().toString()).matches())
                    .map(p -> { try { return info(p); } catch (IOException e) { return null; } })
                    .filter(java.util.Objects::nonNull)
                    .sorted(Comparator.comparing(SupervisionResponse.BackupInfo::createdAt).reversed())
                    .limit(100).toList();
        }
    }

    private SupervisionResponse.BackupInfo info(Path file) throws IOException {
        return new SupervisionResponse.BackupInfo(file.getFileName().toString(), Files.size(file), Files.getLastModifiedTime(file).toInstant());
    }

    private static String yamlDoubleQuoted(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "\\r").replace("\n", "\\n");
    }
}
