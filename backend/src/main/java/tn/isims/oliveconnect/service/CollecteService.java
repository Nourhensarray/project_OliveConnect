package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.dto.CollecteResponse;
import tn.isims.oliveconnect.dto.CollecteUpdateRequest;
import tn.isims.oliveconnect.dto.RefVergerDto;
import tn.isims.oliveconnect.dto.SaisieRequest;
import tn.isims.oliveconnect.dto.SaisieResponse;
import tn.isims.oliveconnect.entity.Collecte;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.Saisie;
import tn.isims.oliveconnect.entity.SourceStatutVerger;
import tn.isims.oliveconnect.entity.StatutCollecte;
import tn.isims.oliveconnect.entity.StatutVergerInfo;
import tn.isims.oliveconnect.entity.Tournee;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ConflictException;
import tn.isims.oliveconnect.exception.ForbiddenOperationException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;
import tn.isims.oliveconnect.repository.CollecteRepository;
import tn.isims.oliveconnect.repository.TourneeRepository;
import tn.isims.oliveconnect.repository.VergerRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CollecteService {

    private final CollecteRepository collecteRepository;
    private final TourneeRepository tourneeRepository;
    private final VergerRepository vergerRepository;
    private final CurrentUserService currentUserService;

    public List<CollecteResponse> listerCollectes(StatutCollecte statut) {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
        List<Collecte> list = statut != null
                ? collecteRepository.findByStatutOrderByUrgenteDescDatePrevueAsc(statut)
                : collecteRepository.findAllByOrderByUrgenteDescDatePrevueAsc();
        return list.stream().map(this::toResponse).toList();
    }

    public List<CollecteResponse> listerMesCollectes() {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        return collecteRepository.findByAgriculteurIdOrderByDatePrevueDesc(agriculteurId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public CollecteResponse modifierCollecte(String id, CollecteUpdateRequest request) {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        if (!ObjectId.isValid(id)) {
            throw new BusinessValidationException("Identifiant de collecte invalide");
        }
        Collecte collecte = collecteRepository.findById(new ObjectId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Collecte introuvable"));
        if (!agriculteurId.equals(collecte.getAgriculteurId())) {
            throw new ForbiddenOperationException("Cette collecte ne vous appartient pas");
        }
        if (collecte.getStatut() != StatutCollecte.A_PLANIFIER && collecte.getStatut() != StatutCollecte.PLANIFIEE) {
            throw new ConflictException("Impossible de modifier une collecte en statut " + collecte.getStatut());
        }
        if (request.datePrevue().isBefore(LocalDate.now(ZoneOffset.UTC))) {
            throw new BusinessValidationException("La date prevue ne peut pas etre passee");
        }

        collecte.setDatePrevue(request.datePrevue().atStartOfDay(ZoneOffset.UTC).toInstant());
        collecte.setQuantiteEstimee(request.quantiteEstimee());
        return toResponse(collecteRepository.save(collecte));
    }

    public CollecteResponse annulerCollecte(String id) {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        if (!ObjectId.isValid(id)) {
            throw new BusinessValidationException("Identifiant de collecte invalide");
        }
        Collecte collecte = collecteRepository.findById(new ObjectId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Collecte introuvable"));
        if (!agriculteurId.equals(collecte.getAgriculteurId())) {
            throw new ForbiddenOperationException("Cette collecte ne vous appartient pas");
        }
        if (collecte.getStatut() != StatutCollecte.A_PLANIFIER && collecte.getStatut() != StatutCollecte.PLANIFIEE) {
            throw new ConflictException("Impossible d'annuler une collecte en statut " + collecte.getStatut());
        }

        collecte.setStatut(StatutCollecte.ANNULEE);
        collecte.setTourneeId(null);
        collecte.setOrdrePassage(null);
        return toResponse(collecteRepository.save(collecte));
    }

    public CollecteResponse consulterCollecte(String id) {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
        if (!ObjectId.isValid(id)) {
            throw new BusinessValidationException("Identifiant de collecte invalide");
        }
        Collecte collecte = collecteRepository.findById(new ObjectId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Collecte introuvable"));
        return toResponse(collecte);
    }

    public CollecteResponse ajouterSaisie(String collecteId, SaisieRequest request) {
        ObjectId chefId = currentUserService.getCurrentUserId(Role.CHEF_EQUIPE);
        if (!ObjectId.isValid(collecteId)) {
            throw new BusinessValidationException("Identifiant de collecte invalide");
        }
        Collecte collecte = collecteRepository.findById(new ObjectId(collecteId))
                .orElseThrow(() -> new ResourceNotFoundException("Collecte introuvable"));

        if (collecte.getTourneeId() == null) {
            throw new ConflictException("Cette collecte n'est rattachee a aucune tournee");
        }
        Tournee tournee = tourneeRepository.findById(collecte.getTourneeId())
                .orElseThrow(() -> new ResourceNotFoundException("Tournee associee introuvable"));
        if (tournee.getChefEquipe() == null || !chefId.equals(tournee.getChefEquipe().getId())) {
            throw new ForbiddenOperationException("Cette collecte ne fait pas partie de vos tournees");
        }
        if (collecte.getStatut() != StatutCollecte.PLANIFIEE && collecte.getStatut() != StatutCollecte.EN_COURS) {
            throw new ConflictException("Impossible d'enregistrer une saisie sur une collecte " + collecte.getStatut());
        }

        Instant now = Instant.now();
        List<Saisie> saisies = collecte.getSaisies() != null ? new ArrayList<>(collecte.getSaisies()) : new ArrayList<>();
        saisies.add(Saisie.builder()
                .id(new ObjectId())
                .dateSaisie(now)
                .quantite(request.quantite())
                .statutVerger(request.statutVerger())
                .commentaire(request.commentaire() != null && !request.commentaire().isBlank()
                        ? request.commentaire().trim()
                        : null)
                .corrigee(false)
                .saisiParId(chefId)
                .build());

        double totalRecolte = saisies.stream()
                .mapToDouble(s -> s.getQuantite() != null ? s.getQuantite() : 0.0)
                .sum();

        collecte.setSaisies(saisies);
        collecte.setQuantiteRecoltee(totalRecolte);
        collecte.setDateReelle(now);
        collecte.setStatut(Boolean.TRUE.equals(request.terminerCollecte())
                ? StatutCollecte.TERMINEE
                : StatutCollecte.EN_COURS);

        Collecte saved = collecteRepository.save(collecte);

        if (collecte.getVerger() != null && collecte.getVerger().getId() != null) {
            vergerRepository.findById(collecte.getVerger().getId()).ifPresent(v -> {
                String campagne = v.getStatut() != null ? v.getStatut().getCampagne() : null;
                v.setStatut(StatutVergerInfo.builder()
                        .valeur(request.statutVerger())
                        .source(SourceStatutVerger.SAISIE)
                        .campagne(campagne)
                        .date(now)
                        .build());
                vergerRepository.save(v);
            });
        }

        return toResponse(saved);
    }

    private CollecteResponse toResponse(Collecte c) {
        RefVergerDto vergerDto = c.getVerger() == null ? null : new RefVergerDto(
                c.getVerger().getId() != null ? c.getVerger().getId().toHexString() : null,
                c.getVerger().getCode(),
                c.getVerger().getNom()
        );
        List<SaisieResponse> saisieDtos = c.getSaisies() == null ? List.of() : c.getSaisies().stream()
                .map(s -> new SaisieResponse(
                        s.getId() != null ? s.getId().toHexString() : null,
                        s.getDateSaisie(),
                        s.getQuantite(),
                        s.getStatutVerger(),
                        s.getCommentaire(),
                        s.getCorrigee()
                ))
                .toList();
        return new CollecteResponse(
                c.getId() != null ? c.getId().toHexString() : null,
                c.getDatePrevue() != null ? c.getDatePrevue().atZone(ZoneOffset.UTC).toLocalDate() : null,
                c.getDateReelle() != null ? c.getDateReelle().atZone(ZoneOffset.UTC).toLocalDate() : null,
                c.getOrdrePassage(),
                c.getUrgente(),
                c.getQuantiteEstimee(),
                c.getQuantiteRecoltee(),
                c.getStatut(),
                c.getAgriculteurId() != null ? c.getAgriculteurId().toHexString() : null,
                vergerDto,
                c.getDemandeId() != null ? c.getDemandeId().toHexString() : null,
                c.getAlerteId() != null ? c.getAlerteId().toHexString() : null,
                c.getTourneeId() != null ? c.getTourneeId().toHexString() : null,
                saisieDtos
        );
    }
}
