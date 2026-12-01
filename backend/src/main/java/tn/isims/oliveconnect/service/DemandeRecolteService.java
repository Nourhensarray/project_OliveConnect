package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.dto.DemandeRecolteCreateRequest;
import tn.isims.oliveconnect.dto.DemandeRecolteResponse;
import tn.isims.oliveconnect.dto.DemandeRecolteUpdateRequest;
import tn.isims.oliveconnect.dto.DemandeRefusRequest;
import tn.isims.oliveconnect.dto.DemandeValidationRequest;
import tn.isims.oliveconnect.dto.RefVergerDto;
import tn.isims.oliveconnect.dto.VergerOptionResponse;
import tn.isims.oliveconnect.entity.Collecte;
import tn.isims.oliveconnect.entity.DemandeRecolte;
import tn.isims.oliveconnect.entity.RefVerger;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.StatutCollecte;
import tn.isims.oliveconnect.entity.StatutDemande;
import tn.isims.oliveconnect.entity.TypeNotification;
import tn.isims.oliveconnect.entity.TypeRecolte;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ConflictException;
import tn.isims.oliveconnect.exception.ForbiddenOperationException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;
import tn.isims.oliveconnect.repository.CollecteRepository;
import tn.isims.oliveconnect.repository.DemandeRecolteRepository;
import tn.isims.oliveconnect.repository.VergerRepository;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DemandeRecolteService {

    private static final String SUIVI_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final DemandeRecolteRepository demandeRecolteRepository;
    private final CollecteRepository collecteRepository;
    private final VergerRepository vergerRepository;
    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;

    public DemandeRecolteResponse declarerRecolte(DemandeRecolteCreateRequest request) {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);

        if (request.dateSouhaitee().isBefore(LocalDate.now(ZoneOffset.UTC))) {
            throw new BusinessValidationException("La date souhaitee ne peut pas etre passee");
        }

        if (!ObjectId.isValid(request.vergerId())) {
            throw new BusinessValidationException("Identifiant de verger invalide");
        }
        ObjectId vergerObjectId = new ObjectId(request.vergerId());

        Verger verger = vergerRepository.findById(vergerObjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Verger introuvable"));

        if (!agriculteurId.equals(verger.getAgriculteurId())) {
            throw new ForbiddenOperationException("Ce verger ne vous appartient pas");
        }

        if (!Boolean.TRUE.equals(verger.getActif())) {
            throw new BusinessValidationException("Ce verger est inactif");
        }

        Instant now = Instant.now();
        String numeroSuivi = genererNumeroSuiviUnique();

        DemandeRecolte demande = DemandeRecolte.builder()
                .numeroSuivi(numeroSuivi)
                .type(request.type())
                .dateSouhaitee(request.dateSouhaitee().atStartOfDay(ZoneOffset.UTC).toInstant())
                .quantiteEstimee(request.quantiteEstimee())
                .photoUrl(normalizeBlank(request.photoUrl()))
                .remarque(normalizeBlank(request.remarque()))
                .statut(StatutDemande.SOUMISE)
                .dateDeclaration(now)
                .agriculteurId(agriculteurId)
                .verger(RefVerger.builder()
                        .id(verger.getId())
                        .code(verger.getCode())
                        .nom(verger.getNom())
                        .build())
                .build();

        DemandeRecolte saved = demandeRecolteRepository.save(demande);

        String notifMessage = String.format(
                "Nouvelle demande de recolte (%s) %s pour le verger %s (%s).",
                saved.getType().name(),
                saved.getNumeroSuivi(),
                verger.getNom(),
                verger.getCode()
        );
        notificationService.notifierRole(
                Role.RESPONSABLE_COLLECTE,
                TypeNotification.DEMANDE,
                notifMessage,
                "demandes_recolte",
                saved.getId()
        );

        return toResponse(saved);
    }

    public List<DemandeRecolteResponse> listerMesDemandes() {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        return demandeRecolteRepository.findByAgriculteurIdOrderByDateDeclarationDesc(agriculteurId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<VergerOptionResponse> listerMesVergersActifs() {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        return vergerRepository.findByAgriculteurIdAndActifTrue(agriculteurId)
                .stream()
                .map(v -> new VergerOptionResponse(
                        v.getId().toHexString(),
                        v.getCode(),
                        v.getNom(),
                        v.getSuperficie(),
                        v.getNbArbres()
                ))
                .toList();
    }

    public List<DemandeRecolteResponse> listerDemandesPourResponsable(StatutDemande statut) {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
        List<DemandeRecolte> list = statut != null
                ? demandeRecolteRepository.findByStatutOrderByTypeDescDateDeclarationAsc(statut)
                : demandeRecolteRepository.findAll().stream()
                        .sorted(Comparator
                                .comparing((DemandeRecolte d) -> d.getType() == TypeRecolte.URGENTE ? 0 : 1)
                                .thenComparing(DemandeRecolte::getDateDeclaration,
                                        Comparator.nullsLast(Comparator.naturalOrder())))
                        .toList();
        return list.stream().map(this::toResponse).toList();
    }

    public DemandeRecolteResponse validerDemande(String id, DemandeValidationRequest request) {
        ObjectId rcId = currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
        DemandeRecolte demande = findDemandeById(id);

        if (demande.getStatut() != StatutDemande.SOUMISE) {
            throw new ConflictException("Seule une demande soumise peut etre validee");
        }

        Instant datePrevue = demande.getDateSouhaitee();
        if (request != null && request.datePrevue() != null) {
            if (request.datePrevue().isBefore(LocalDate.now(ZoneOffset.UTC))) {
                throw new BusinessValidationException("La date prevue ne peut pas etre passee");
            }
            datePrevue = request.datePrevue().atStartOfDay(ZoneOffset.UTC).toInstant();
        }

        demande.setStatut(StatutDemande.VALIDEE);
        demande.setTraiteParId(rcId);
        DemandeRecolte saved = demandeRecolteRepository.save(demande);

        if (!collecteRepository.existsByDemandeId(saved.getId())) {
            Collecte collecte = Collecte.builder()
                    .datePrevue(datePrevue)
                    .urgente(saved.getType() == TypeRecolte.URGENTE)
                    .quantiteEstimee(saved.getQuantiteEstimee())
                    .statut(StatutCollecte.A_PLANIFIER)
                    .agriculteurId(saved.getAgriculteurId())
                    .verger(saved.getVerger())
                    .demandeId(saved.getId())
                    .build();
            collecteRepository.save(collecte);
        }

        notificationService.notifier(
                saved.getAgriculteurId(),
                TypeNotification.DEMANDE,
                "Votre demande " + saved.getNumeroSuivi() + " a ete validee.",
                "demandes_recolte",
                saved.getId()
        );

        return toResponse(saved);
    }

    public DemandeRecolteResponse refuserDemande(String id, DemandeRefusRequest request) {
        ObjectId rcId = currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
        DemandeRecolte demande = findDemandeById(id);

        if (demande.getStatut() != StatutDemande.SOUMISE) {
            throw new ConflictException("Seule une demande soumise peut etre refusee");
        }

        String motif = request.motifRefus().trim();
        demande.setStatut(StatutDemande.REFUSEE);
        demande.setMotifRefus(motif);
        demande.setTraiteParId(rcId);
        DemandeRecolte saved = demandeRecolteRepository.save(demande);

        notificationService.notifier(
                saved.getAgriculteurId(),
                TypeNotification.DEMANDE,
                "Votre demande " + saved.getNumeroSuivi() + " a ete refusee : " + motif,
                "demandes_recolte",
                saved.getId()
        );

        return toResponse(saved);
    }

    public DemandeRecolteResponse modifierDemande(String id, DemandeRecolteUpdateRequest request) {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        DemandeRecolte demande = findDemandeById(id);

        if (!agriculteurId.equals(demande.getAgriculteurId())) {
            throw new ForbiddenOperationException("Cette demande ne vous appartient pas");
        }
        if (demande.getStatut() != StatutDemande.SOUMISE) {
            throw new ConflictException("Seule une demande soumise peut etre modifiee");
        }
        if (request.dateSouhaitee().isBefore(LocalDate.now(ZoneOffset.UTC))) {
            throw new BusinessValidationException("La date souhaitee ne peut pas etre passee");
        }

        demande.setType(request.type());
        demande.setDateSouhaitee(request.dateSouhaitee().atStartOfDay(ZoneOffset.UTC).toInstant());
        demande.setQuantiteEstimee(request.quantiteEstimee());
        demande.setRemarque(normalizeBlank(request.remarque()));

        return toResponse(demandeRecolteRepository.save(demande));
    }

    public DemandeRecolteResponse annulerDemande(String id) {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        DemandeRecolte demande = findDemandeById(id);

        if (!agriculteurId.equals(demande.getAgriculteurId())) {
            throw new ForbiddenOperationException("Cette demande ne vous appartient pas");
        }
        if (demande.getStatut() != StatutDemande.SOUMISE) {
            throw new ConflictException("Seule une demande soumise peut etre annulee");
        }

        demande.setStatut(StatutDemande.ANNULEE);
        return toResponse(demandeRecolteRepository.save(demande));
    }

    private DemandeRecolte findDemandeById(String rawId) {
        if (!ObjectId.isValid(rawId)) {
            throw new BusinessValidationException("Identifiant de demande invalide");
        }
        return demandeRecolteRepository.findById(new ObjectId(rawId))
                .orElseThrow(() -> new ResourceNotFoundException("Demande de recolte introuvable"));
    }

    private String genererNumeroSuiviUnique() {
        String datePart = LocalDate.now(ZoneOffset.UTC).format(DATE_FMT);
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder suffix = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                suffix.append(SUIVI_CHARS.charAt(RANDOM.nextInt(SUIVI_CHARS.length())));
            }
            String candidate = "DR-" + datePart + "-" + suffix;
            if (!demandeRecolteRepository.existsByNumeroSuivi(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Impossible de generer un numero de suivi unique");
    }

    private String normalizeBlank(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private DemandeRecolteResponse toResponse(DemandeRecolte demande) {
        RefVergerDto vergerDto = demande.getVerger() == null ? null : new RefVergerDto(
                demande.getVerger().getId() != null ? demande.getVerger().getId().toHexString() : null,
                demande.getVerger().getCode(),
                demande.getVerger().getNom()
        );
        return new DemandeRecolteResponse(
                demande.getId() != null ? demande.getId().toHexString() : null,
                demande.getNumeroSuivi(),
                demande.getType(),
                demande.getDateSouhaitee() != null
                        ? demande.getDateSouhaitee().atZone(ZoneOffset.UTC).toLocalDate()
                        : null,
                demande.getQuantiteEstimee(),
                demande.getPhotoUrl(),
                demande.getRemarque(),
                demande.getStatut(),
                demande.getMotifRefus(),
                demande.getDateDeclaration(),
                demande.getAgriculteurId() != null ? demande.getAgriculteurId().toHexString() : null,
                vergerDto
        );
    }
}
