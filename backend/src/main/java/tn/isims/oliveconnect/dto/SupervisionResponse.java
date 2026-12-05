package tn.isims.oliveconnect.dto;

import java.time.Instant;
import java.util.List;

public record SupervisionResponse(
        Instant checkedAt,
        boolean mongodbAvailable,
        boolean backupDirectoryAvailable,
        long backupCount,
        long freeBytes,
        List<BackupInfo> backups) {
    public record BackupInfo(String fileName, long sizeBytes, Instant createdAt) {}
}
