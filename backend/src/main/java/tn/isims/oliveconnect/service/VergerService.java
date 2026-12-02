package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.dto.LocalisationDto;
import tn.isims.oliveconnect.dto.ParcelleRequest;
import tn.isims.oliveconnect.dto.ParcelleResponse;
import tn.isims.oliveconnect.dto.RefVarieteDto;
import tn.isims.oliveconnect.dto.StatutVergerDto;
import tn.isims.oliveconnect.dto.VergerResponse;
import tn.isims.oliveconnect.dto.VergerSaveRequest;
import tn.isims.oliveconnect.entity.Parcelle;
import tn.isims.oliveconnect.entity.RefVariete;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.SourceStatutVerger;
import tn.isims.oliveconnect.entity.StatutVerger;
import tn.isims.oliveconnect.entity.StatutVergerInfo;
import tn.isims.oliveconnect.entity.Variete;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ConflictException;
import tn.isims.oliveconnect.exception.ForbiddenOperationException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;
import tn.isims.oliveconnect.repository.VarieteRepository;
import tn.isims.oliveconnect.repository.VergerRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class VergerService {

    private final VergerRepository vergerRepository;
    private final VarieteRepository varieteRepository;
    private final CurrentUserService currentUserService;
    private final MongoTemplate mongoTemplate;

    public VergerResponse creerVerger(VergerSaveRequest request) {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        String code = request.code().trim();

        if (vergerRepository.existsByCode(code)) {
            throw new ConflictException("Un verger avec ce code existe deja : " + code);
        }

        List<Parcelle> parcelles = buildAndValidateParcelles(request.parcelles(), null);
        double totalSuperficie = calculerSuperficieTotale(parcelles);
        int totalArbres = calculerNbArbresTotal(parcelles);

        StatutVergerInfo statutInitial = StatutVergerInfo.builder()
                .valeur(request.statutInitial() != null ? request.statutInitial() : StatutVerger.NON_MUR)
                .source(SourceStatutVerger.INITIAL)
                .campagne(resolveCampagne(request.campagne()))
                .date(Instant.now())
                .build();

        Verger verger = Verger.builder()
                .code(code)
                .nom(request.nom().trim())
                .actif(true)
                .agriculteurId(agriculteurId)
                .localisation(new GeoJsonPoint(request.localisation().longitude(), request.localisation().latitude()))
                .parcelles(parcelles)
                .superficie(totalSuperficie)
                .nbArbres(totalArbres)
                .statut(statutInitial)
                .rendementEstime(request.rendementEstime())
                .build();

        return toResponse(saveWithDuplicateTranslation(verger));
    }

    public VergerResponse modifierVerger(String id, VergerSaveRequest request) {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        Verger verger = findOwnedVerger(id, agriculteurId);

        if (!Boolean.TRUE.equals(verger.getActif())) {
            throw new ConflictException("Impossible de modifier un verger annule");
        }

        String code = request.code().trim();
        if (vergerRepository.existsByCodeAndIdNot(code, verger.getId())) {
            throw new ConflictException("Un verger avec ce code existe deja : " + code);
        }

        List<Parcelle> parcelles = buildAndValidateParcelles(request.parcelles(), verger.getId());
        verger.setCode(code);
        verger.setNom(request.nom().trim());
        verger.setLocalisation(new GeoJsonPoint(request.localisation().longitude(), request.localisation().latitude()));
        verger.setParcelles(parcelles);
        verger.setSuperficie(calculerSuperficieTotale(parcelles));
        verger.setNbArbres(calculerNbArbresTotal(parcelles));
        verger.setRendementEstime(request.rendementEstime());

        return toResponse(saveWithDuplicateTranslation(verger));
    }

    public VergerResponse annulerVerger(String id) {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        Verger verger = findOwnedVerger(id, agriculteurId);

        if (!Boolean.TRUE.equals(verger.getActif())) {
            throw new ConflictException("Ce verger est deja annule");
        }

        verger.setActif(false);
        return toResponse(vergerRepository.save(verger));
    }

    public VergerResponse consulterVerger(String id) {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        return toResponse(findOwnedVerger(id, agriculteurId));
    }

    public List<VergerResponse> listerMesVergers(Boolean actif) {
        ObjectId agriculteurId = currentUserService.getCurrentUserId(Role.AGRICULTEUR);
        List<Verger> vergers = Boolean.TRUE.equals(actif)
                ? vergerRepository.findByAgriculteurIdAndActifTrue(agriculteurId)
                : vergerRepository.findByAgriculteurId(agriculteurId);

        if (Boolean.FALSE.equals(actif)) {
            vergers = vergers.stream().filter(v -> Boolean.FALSE.equals(v.getActif())).toList();
        }
        return vergers.stream().map(this::toResponse).toList();
    }

    public List<VergerResponse> listerVergersPourCarte() {
        ObjectId userId = currentUserService.getCurrentUserId(Role.AGRICULTEUR, Role.RESPONSABLE_COLLECTE);
        List<Verger> vergers;
        try {
            currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
            vergers = vergerRepository.findAll().stream()
                    .filter(v -> Boolean.TRUE.equals(v.getActif()))
                    .toList();
        } catch (ForbiddenOperationException ex) {
            vergers = vergerRepository.findByAgriculteurIdAndActifTrue(userId);
        }
        return vergers.stream().map(this::toResponse).toList();
    }

    private Verger findOwnedVerger(String rawId, ObjectId agriculteurId) {
        if (!ObjectId.isValid(rawId)) {
            throw new BusinessValidationException("Identifiant de verger invalide");
        }
        Verger verger = vergerRepository.findById(new ObjectId(rawId))
                .orElseThrow(() -> new ResourceNotFoundException("Verger introuvable"));
        if (!agriculteurId.equals(verger.getAgriculteurId())) {
            throw new ForbiddenOperationException("Ce verger ne vous appartient pas");
        }
        return verger;
    }

    private List<Parcelle> buildAndValidateParcelles(List<ParcelleRequest> requests, ObjectId excludeVergerId) {
        if (requests == null || requests.isEmpty() || requests.size() > 50) {
            throw new BusinessValidationException("Un verger doit contenir entre 1 et 50 parcelles");
        }

        Set<String> seenCodes = new HashSet<>();
        List<Parcelle> parcelles = new ArrayList<>(requests.size());

        for (ParcelleRequest req : requests) {
            String parcelleCode = req.code().trim();
            if (!seenCodes.add(parcelleCode)) {
                throw new ConflictException("Code de parcelle en doublon dans le verger : " + parcelleCode);
            }
            if (req.superficie() == null || req.superficie() <= 0) {
                throw new BusinessValidationException("La superficie d'une parcelle doit etre strictement positive");
            }
            if (req.nbArbres() == null || req.nbArbres() < 0) {
                throw new BusinessValidationException("Le nombre d'arbres doit etre positif ou nul");
            }
            if (!ObjectId.isValid(req.varieteId())) {
                throw new BusinessValidationException("Identifiant de variete invalide : " + req.varieteId());
            }

            Variete variete = varieteRepository.findById(new ObjectId(req.varieteId()))
                    .orElseThrow(() -> new ResourceNotFoundException("Variete introuvable : " + req.varieteId()));

            parcelles.add(Parcelle.builder()
                    .code(parcelleCode)
                    .superficie(req.superficie())
                    .nbArbres(req.nbArbres())
                    .variete(RefVariete.builder()
                            .id(variete.getId())
                            .code(variete.getCode())
                            .nom(variete.getNom())
                            .typeOlive(variete.getTypeOlive())
                            .build())
                    .build());
        }

        verifierUniciteCodesParcellesEnBase(seenCodes, excludeVergerId);
        return parcelles;
    }

    private void verifierUniciteCodesParcellesEnBase(Set<String> codes, ObjectId excludeVergerId) {
        Criteria criteria = Criteria.where("parcelles.code").in(codes);
        if (excludeVergerId != null) {
            criteria = criteria.and("_id").ne(excludeVergerId);
        }
        Verger conflictVerger = mongoTemplate.findOne(Query.query(criteria), Verger.class);
        if (conflictVerger != null && conflictVerger.getParcelles() != null) {
            String duplicateCode = conflictVerger.getParcelles().stream()
                    .map(Parcelle::getCode)
                    .filter(codes::contains)
                    .findFirst()
                    .orElse("");
            throw new ConflictException("Code de parcelle deja utilise dans un autre verger : " + duplicateCode);
        }
    }

    private Verger saveWithDuplicateTranslation(Verger verger) {
        try {
            return vergerRepository.save(verger);
        } catch (DuplicateKeyException ex) {
            String msg = ex.getMessage();
            if (msg != null && msg.contains("parcelles.code")) {
                throw new ConflictException("Code de parcelle deja utilise dans un autre verger");
            }
            throw new ConflictException("Un verger avec ce code existe deja");
        }
    }

    private double calculerSuperficieTotale(List<Parcelle> parcelles) {
        double sum = parcelles.stream().mapToDouble(Parcelle::getSuperficie).sum();
        return Math.round(sum * 10000.0) / 10000.0;
    }

    private int calculerNbArbresTotal(List<Parcelle> parcelles) {
        return parcelles.stream().mapToInt(Parcelle::getNbArbres).sum();
    }

    private String resolveCampagne(String requested) {
        if (requested != null && !requested.isBlank()) {
            return requested.trim();
        }
        LocalDate now = LocalDate.now(ZoneOffset.UTC);
        int startYear = now.getMonthValue() >= 9 ? now.getYear() : now.getYear() - 1;
        return startYear + "-" + (startYear + 1);
    }

    private VergerResponse toResponse(Verger v) {
        LocalisationDto loc = v.getLocalisation() == null ? null : new LocalisationDto(
                v.getLocalisation().getX(),
                v.getLocalisation().getY()
        );
        List<ParcelleResponse> parcelleResponses = v.getParcelles() == null ? List.of() : v.getParcelles().stream()
                .map(p -> new ParcelleResponse(
                        p.getCode(),
                        p.getSuperficie(),
                        p.getNbArbres(),
                        p.getVariete() == null ? null : new RefVarieteDto(
                                p.getVariete().getId() != null ? p.getVariete().getId().toHexString() : null,
                                p.getVariete().getCode(),
                                p.getVariete().getNom(),
                                p.getVariete().getTypeOlive()
                        )
                ))
                .toList();
        StatutVergerDto statutDto = v.getStatut() == null ? null : new StatutVergerDto(
                v.getStatut().getValeur(),
                v.getStatut().getSource(),
                v.getStatut().getCampagne(),
                v.getStatut().getDate()
        );
        return new VergerResponse(
                v.getId() != null ? v.getId().toHexString() : null,
                v.getCode(),
                v.getNom(),
                v.getActif(),
                v.getAgriculteurId() != null ? v.getAgriculteurId().toHexString() : null,
                loc,
                parcelleResponses,
                v.getSuperficie(),
                v.getNbArbres(),
                statutDto,
                v.getRendementEstime()
        );
    }
}
