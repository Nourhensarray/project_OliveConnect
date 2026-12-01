package tn.isims.oliveconnect.dto;

import tn.isims.oliveconnect.entity.TypeNotification;

import java.time.Instant;

public record NotificationResponse(
        String id,
        TypeNotification type,
        String message,
        Instant dateEnvoi,
        Boolean lue,
        String entiteType,
        String entiteId
) {
}
