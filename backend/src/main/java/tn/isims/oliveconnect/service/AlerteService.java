package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.dto.AlerteCreateRequest;
import tn.isims.oliveconnect.dto.AlerteResponse;
import tn.isims.oliveconnect.dto.CollecteResponse;
import tn.isims.oliveconnect.dto.LocalisationDto;
import tn.isims.oliveconnect.dto.RefVergerDto;
import tn.isims.oliveconnect.entity.Alerte;
import tn.isims.oliveconnect.entity.Collecte;
import tn.isims.oliveconnect.entity.RefVerger;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.StatutAlerte;
import tn.isims.oliveconnect.entity.StatutCollecte;
import tn.isims.oliveconnect.entity.TypeNotification;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ConflictException;
import tn.isims.oliveconnect.exception.ForbiddenOperationException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;
import tn.isims.oliveconnect.repository.AlerteRepository;
import tn.isims.oliveconnect.repository.CollecteRepository;
import tn.isims.oliveconnect.repository.VergerRepository;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AlerteService {

    private final AlerteRepository alerteRepository;
    private final VergerRepository vergerRepository;
    private final CollecteRepository collecteRepository;
    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;

    public AlerteResponse signalerAlerte(AlerteCreateRequest request) {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);

        Alerte previous = alerteRepository.findByClientRequestIdAndAgriculteurId(request.clientRequestId(), agriculteurId).orElse(null);
        if (previous != null) return toResponse(previous);

        if (!ObjectId.isValid(request.vergerId())) {
            throw new BusinessValidationException("Identifiant de verger invalide");
        }
        Verger verger = vergerRepository.findById(new ObjectId(request.vergerId()))
                .orElseThrow(() -> new ResourceNotFoundException("Verger introuvable"));
        if (!agriculteurId.equals(verger.getAgriculteurId())) {
            throw new ForbiddenOperationException("Ce verger ne vous appartient pas");
        }
        if (!Boolean.TRUE.equals(verger.getActif())) {
            throw new BusinessValidationException("Ce verger est inactif");
        }

        GeoJsonPoint position = request.position() != null
                ? new GeoJsonPoint(request.position().longitude(), request.position().latitude())
                : verger.getLocalisation();
        if (position == null) {
            throw new BusinessValidationException("La position GPS est obligatoire");
        }

        Instant now = Instant.now();
        Alerte alerte = Alerte.builder()
                .clientRequestId(request.clientRequestId())
                .type(request.type())
                .description(normalizeBlank(request.description()))
                .position(position)
                .photoUrl(normalizeBlank(request.photoUrl()))
                .urgente(Boolean.TRUE.equals(request.urgente()))
                .statut(StatutAlerte.NOUVELLE)
                .dateSignalement(now)
                .agriculteurId(agriculteurId)
                .verger(RefVerger.builder()
                        .id(verger.getId())
                        .code(verger.getCode())
                        .nom(verger.getNom())
                        .build())
                .build();

        Alerte saved;
        try {
            saved = alerteRepository.save(alerte);
        } catch (DuplicateKeyException ex) {
            // L'index unique ferme la course entre deux retries simultanés du même envoi hors ligne.
            Alerte duplicate = alerteRepository.findByClientRequestIdAndAgriculteurId(request.clientRequestId(), agriculteurId)
                    .orElseThrow(() -> new ConflictException("Le signalement a déjà été enregistré"));
            return toResponse(duplicate);
        }

        notificationService.notifierRole(
                Role.RESPONSABLE_COLLECTE,
                TypeNotification.ALERTE,
                String.format("Nouvelle alerte (%s) signalee sur le verger %s (%s).",
                        saved.getType().name(), verger.getNom(), verger.getCode()),
                "alertes",
                saved.getId()
        );

        return toResponse(saved);
    }

    public List<AlerteResponse> listerMesAlertes() {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        return alerteRepository.findByAgriculteurIdOrderByDateSignalementDesc(agriculteurId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<AlerteResponse> listerAlertes(StatutAlerte statut) {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
        List<Alerte> list = statut != null
                ? alerteRepository.findByStatutOrderByUrgenteDescDateSignalementDesc(statut)
                : alerteRepository.findAllByOrderByUrgenteDescDateSignalementDesc();
        return list.stream().map(this::toResponse).toList();
    }

    public AlerteResponse prendreEnCharge(String id) {
        ObjectId rcId = currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
        Alerte alerte = findById(id);

        if (alerte.getStatut() != StatutAlerte.NOUVELLE) {
            throw new ConflictException("Seule une alerte NOUVELLE peut etre prise en charge");
        }
        alerte.setStatut(StatutAlerte.EN_TRAITEMENT);
        alerte.setDatePriseEnCharge(Instant.now());
        alerte.setTraiteParId(rcId);

        Alerte saved = alerteRepository.save(alerte);
        notificationService.notifier(
                saved.getAgriculteurId(),
                TypeNotification.ALERTE,
                "Votre alerte " + saved.getType() + " est prise en charge.",
                "alertes",
                saved.getId()
        );
        return toResponse(saved);
    }

    public CollecteResponse genererCollecteUrgente(String id) {
        ObjectId rcId = currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
        Alerte alerte = findById(id);

        if (alerte.getStatut() != StatutAlerte.EN_TRAITEMENT) {
            throw new ConflictException("Une collecte urgente peut etre creee seulement pour une alerte EN_TRAITEMENT");
        }
        if (collecteRepository.existsByAlerteId(alerte.getId())) {
            throw new ConflictException("Une collecte urgente a deja ete generee pour cette alerte");
        }

        Instant now = Instant.now();
        Collecte collecte = Collecte.builder()
                .datePrevue(now)
                .urgente(true)
                .statut(StatutCollecte.A_PLANIFIER)
                .agriculteurId(alerte.getAgriculteurId())
                .verger(alerte.getVerger())
                .alerteId(alerte.getId())
                .build();
        Collecte savedCollecte;
        try {
            savedCollecte = collecteRepository.save(collecte);
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("Une collecte urgente a deja ete generee pour cette alerte");
        }

        alerte.setUrgente(true);
        alerte.setTraiteParId(rcId);
        alerteRepository.save(alerte);

        notificationService.notifier(
                alerte.getAgriculteurId(),
                TypeNotification.ALERTE,
                "Une collecte urgente a ete creee suite a votre alerte " + alerte.getType() + ".",
                "collectes",
                savedCollecte.getId()
        );

        return new CollecteResponse(
                savedCollecte.getId().toHexString(),
                savedCollecte.getDatePrevue().atZone(ZoneOffset.UTC).toLocalDate(),
                null,
                null,
                savedCollecte.getUrgente(),
                null,
                null,
                savedCollecte.getStatut(),
                savedCollecte.getAgriculteurId().toHexString(),
                savedCollecte.getVerger() == null ? null : new RefVergerDto(
                        savedCollecte.getVerger().getId().toHexString(),
                        savedCollecte.getVerger().getCode(),
                        savedCollecte.getVerger().getNom()
                ),
                null,
                savedCollecte.getAlerteId().toHexString(),
                null,
                List.of()
        );
    }

    public AlerteResponse cloturer(String id) {
        ObjectId rcId = currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
        Alerte alerte = findById(id);

        if (alerte.getStatut() != StatutAlerte.TRAITEE) {
            throw new ConflictException("Seule une alerte TRAITEE peut etre cloturee");
        }
        Instant now = Instant.now();
        if (alerte.getDatePriseEnCharge() == null) {
            alerte.setDatePriseEnCharge(now);
        }
        alerte.setStatut(StatutAlerte.CLOTUREE);
        alerte.setDateCloture(now);
        alerte.setTraiteParId(rcId);

        Alerte saved = alerteRepository.save(alerte);
        notificationService.notifier(
                saved.getAgriculteurId(),
                TypeNotification.ALERTE,
                "Votre alerte " + saved.getType() + " a ete cloturee.",
                "alertes",
                saved.getId()
        );
        return toResponse(saved);
    }

    public AlerteResponse marquerTraitee(String id) {
        ObjectId rcId = currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
        Alerte alerte = findById(id);
        if (alerte.getStatut() != StatutAlerte.EN_TRAITEMENT) {
            throw new ConflictException("Seule une alerte EN_TRAITEMENT peut etre marquee TRAITEE");
        }
        Instant now = Instant.now();
        alerte.setStatut(StatutAlerte.TRAITEE);
        alerte.setDateTraitement(now);
        alerte.setTraiteParId(rcId);
        Alerte saved = alerteRepository.save(alerte);
        notificationService.notifier(saved.getAgriculteurId(), TypeNotification.ALERTE,
                "Votre alerte " + saved.getType() + " a ete traitee.", "alertes", saved.getId());
        return toResponse(saved);
    }

    private Alerte findById(String rawId) {
        if (!ObjectId.isValid(rawId)) {
            throw new BusinessValidationException("Identifiant d'alerte invalide");
        }
        return alerteRepository.findById(new ObjectId(rawId))
                .orElseThrow(() -> new ResourceNotFoundException("Alerte introuvable"));
    }

    private String normalizeBlank(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private AlerteResponse toResponse(Alerte a) {
        return new AlerteResponse(
                a.getId() != null ? a.getId().toHexString() : null,
                a.getType(),
                a.getDescription(),
                a.getPosition() == null ? null : new LocalisationDto(a.getPosition().getX(), a.getPosition().getY()),
                a.getPhotoUrl(),
                a.getUrgente(),
                a.getStatut(),
                a.getDateSignalement(),
                a.getDatePriseEnCharge(),
                a.getDateTraitement(),
                a.getDateCloture(),
                a.getAgriculteurId() != null ? a.getAgriculteurId().toHexString() : null,
                a.getVerger() == null ? null : new RefVergerDto(
                        a.getVerger().getId() != null ? a.getVerger().getId().toHexString() : null,
                        a.getVerger().getCode(),
                        a.getVerger().getNom()
                ),
                a.getTraiteParId() != null ? a.getTraiteParId().toHexString() : null
        );
    }
}
