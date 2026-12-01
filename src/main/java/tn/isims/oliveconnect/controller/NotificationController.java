package tn.isims.oliveconnect.controller;

import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.dto.NotificationResponse;
import tn.isims.oliveconnect.entity.Notification;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ForbiddenOperationException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;
import tn.isims.oliveconnect.repository.NotificationRepository;
import tn.isims.oliveconnect.service.CurrentUserService;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final CurrentUserService currentUserService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<NotificationResponse>> mesNotifications() {
        ObjectId userId = currentUserService.getCurrentUserId();
        return ResponseEntity.ok(
                notificationRepository.findByDestinataireIdOrderByDateEnvoiDesc(userId)
                        .stream()
                        .map(this::toResponse)
                        .toList()
        );
    }

    @PatchMapping("/{id}/lue")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificationResponse> marquerCommeLue(@PathVariable String id) {
        ObjectId userId = currentUserService.getCurrentUserId();
        if (!ObjectId.isValid(id)) {
            throw new BusinessValidationException("Identifiant de notification invalide");
        }
        Notification notif = notificationRepository.findById(new ObjectId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Notification introuvable"));
        if (!userId.equals(notif.getDestinataireId())) {
            throw new ForbiddenOperationException("Cette notification ne vous appartient pas");
        }
        notif.setLue(true);
        return ResponseEntity.ok(toResponse(notificationRepository.save(notif)));
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId() != null ? n.getId().toHexString() : null,
                n.getType(),
                n.getMessage(),
                n.getDateEnvoi(),
                n.getLue(),
                n.getEntiteType(),
                n.getEntiteId() != null ? n.getEntiteId().toHexString() : null
        );
    }
}
