package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.entity.Notification;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.TypeNotification;
import tn.isims.oliveconnect.repository.NotificationRepository;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final CurrentUserService currentUserService;

    public void notifier(ObjectId destinataireId, TypeNotification type, String message,
                         String entiteType, ObjectId entiteId) {
        if (destinataireId == null) {
            return;
        }
        Notification notification = Notification.builder()
                .destinataireId(destinataireId)
                .type(type)
                .message(message)
                .dateEnvoi(Instant.now())
                .lue(false)
                .entiteType(entiteType)
                .entiteId(entiteId)
                .build();
        notificationRepository.save(notification);
    }

    public void notifierRole(Role role, TypeNotification type, String message,
                             String entiteType, ObjectId entiteId) {
        List<ObjectId> destinataires = currentUserService.findActiveUserIdsByRole(role);
        if (destinataires.isEmpty()) {
            log.debug("Aucun utilisateur actif trouve pour le role {} lors de l'envoi de notification", role);
            return;
        }
        Instant now = Instant.now();
        List<Notification> batch = destinataires.stream()
                .map(destId -> Notification.builder()
                        .destinataireId(destId)
                        .type(type)
                        .message(message)
                        .dateEnvoi(now)
                        .lue(false)
                        .entiteType(entiteType)
                        .entiteId(entiteId)
                        .build())
                .toList();
        notificationRepository.saveAll(batch);
    }
}
