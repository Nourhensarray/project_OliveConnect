package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.dto.AffectationRequest;
import tn.isims.oliveconnect.dto.AffectationResponse;
import tn.isims.oliveconnect.dto.ChefEquipeOptionResponse;
import tn.isims.oliveconnect.dto.CollecteResponse;
import tn.isims.oliveconnect.dto.DisponibiliteRessourceResponse;
import tn.isims.oliveconnect.dto.RefPressoirDto;
import tn.isims.oliveconnect.dto.RefRessourceDto;
import tn.isims.oliveconnect.dto.RefUserDto;
import tn.isims.oliveconnect.dto.RefVergerDto;
import tn.isims.oliveconnect.dto.SaisieResponse;
import tn.isims.oliveconnect.dto.TourneeCreateRequest;
import tn.isims.oliveconnect.dto.TourneeResponse;
import tn.isims.oliveconnect.entity.Affectation;
import tn.isims.oliveconnect.entity.Collecte;
import tn.isims.oliveconnect.entity.EtatRessource;
import tn.isims.oliveconnect.entity.Pressoir;
import tn.isims.oliveconnect.entity.RefPressoir;
import tn.isims.oliveconnect.entity.RefRessource;
import tn.isims.oliveconnect.entity.RefUser;
import tn.isims.oliveconnect.entity.Ressource;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.StatutCollecte;
import tn.isims.oliveconnect.entity.StatutTournee;
import tn.isims.oliveconnect.entity.Tournee;
import tn.isims.oliveconnect.entity.TypeNotification;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ConflictException;
import tn.isims.oliveconnect.exception.ForbiddenOperationException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;
import tn.isims.oliveconnect.repository.CollecteRepository;
import tn.isims.oliveconnect.repository.PressoirRepository;
import tn.isims.oliveconnect.repository.RessourceRepository;
import tn.isims.oliveconnect.repository.TourneeRepository;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TourneeService {

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TourneeRepository tourneeRepository;
    private final CollecteRepository collecteRepository;
    private final PressoirRepository pressoirRepository;
    private final RessourceRepository ressourceRepository;
    private final RessourceService ressourceService;
    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;
    private final MongoTemplate mongoTemplate;

    public TourneeResponse planifierTournee(TourneeCreateRequest request) {
        ObjectId rcId = currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);

        if (!request.heureDebut().isBefore(request.heureFin())) {
            throw new BusinessValidationException("L'heure de debut doit etre anterieure a l'heure de fin");
        }

        String code = (request.code() != null && !request.code().isBlank())
                ? request.code().trim()
                : genererCodeUnique();
        if (tourneeRepository.existsByCode(code)) {
            throw new ConflictException("Une tournee avec ce code existe deja : " + code);
        }

        RefUser chefEquipe = loadChefEquipe(request.chefEquipeId());
        Pressoir pressoir = loadPressoir(request.pressoirId());
        List<Collecte> collectes = loadAndValidateCollectes(request.collecteIds());
        List<Affectation> affectations = buildAffectations(
                request.affectations(), request.heureDebut(), request.heureFin(), rcId);

        double quantiteTotale = collectes.stream()
                .mapToDouble(c -> c.getQuantiteEstimee() != null ? c.getQuantiteEstimee() : 0.0)
                .sum();

        Tournee tournee = Tournee.builder()
                .code(code)
                .heureDebut(request.heureDebut())
                .heureFin(request.heureFin())
                .statut(StatutTournee.PLANIFIEE)
                .quantiteTotale(quantiteTotale)
                .chefEquipe(chefEquipe)
                .planifieParId(rcId)
                .pressoir(RefPressoir.builder()
                        .id(pressoir.getId())
                        .code(pressoir.getCode())
                        .nom(pressoir.getNom())
                        .build())
                .affectations(affectations)
                .build();

        Tournee saved = tourneeRepository.save(tournee);

        for (int i = 0; i < collectes.size(); i++) {
            Collecte c = collectes.get(i);
            c.setTourneeId(saved.getId());
            c.setOrdrePassage(i + 1);
            c.setStatut(StatutCollecte.PLANIFIEE);
        }
        List<Collecte> savedCollectes = collecteRepository.saveAll(collectes);

        notificationService.notifier(
                chefEquipe.getId(),
                TypeNotification.PLANIFICATION,
                "Nouvelle tournee " + saved.getCode() + " planifiee (" + savedCollectes.size() + " collecte(s)).",
                "tournees",
                saved.getId()
        );

        return toResponse(saved, savedCollectes);
    }

    public List<TourneeResponse> listerTournees(StatutTournee statut) {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE, Role.RESPONSABLE_LOGISTIQUE);
        List<Tournee> list = statut != null
                ? tourneeRepository.findByStatutOrderByHeureDebutDesc(statut)
                : tourneeRepository.findAllByOrderByHeureDebutDesc();
        return list.stream()
                .map(t -> toResponse(t, collecteRepository.findByTourneeIdOrderByOrdrePassageAsc(t.getId())))
                .toList();
    }

    public TourneeResponse ajouterAffectation(String tourneeId, AffectationRequest request) {
        ObjectId actorId = currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE, Role.RESPONSABLE_LOGISTIQUE);
        if (!ObjectId.isValid(tourneeId)) {
            throw new BusinessValidationException("Identifiant de tournee invalide");
        }
        Tournee tournee = tourneeRepository.findById(new ObjectId(tourneeId))
                .orElseThrow(() -> new ResourceNotFoundException("Tournee introuvable"));
        if (tournee.getStatut() != StatutTournee.PLANIFIEE && tournee.getStatut() != StatutTournee.DEMARREE) {
            throw new ConflictException("Impossible d'affecter une ressource a une tournee " + tournee.getStatut());
        }

        List<Affectation> existing = tournee.getAffectations() != null
                ? new ArrayList<>(tournee.getAffectations())
                : new ArrayList<>();
        if (existing.size() >= 100) {
            throw new BusinessValidationException("Nombre maximal d'affectations (100) atteint");
        }

        Affectation added = createValidatedAffectation(
                request, tournee.getHeureDebut(), tournee.getHeureFin(), actorId, tournee.getId());
        existing.add(added);
        tournee.setAffectations(existing);
        Tournee saved = tourneeRepository.save(tournee);
        return toResponse(saved, collecteRepository.findByTourneeIdOrderByOrdrePassageAsc(saved.getId()));
    }

    public TourneeResponse retirerAffectation(String tourneeId, String affectationId) {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE, Role.RESPONSABLE_LOGISTIQUE);
        if (!ObjectId.isValid(tourneeId) || !ObjectId.isValid(affectationId)) {
            throw new BusinessValidationException("Identifiant invalide");
        }
        Tournee tournee = tourneeRepository.findById(new ObjectId(tourneeId))
                .orElseThrow(() -> new ResourceNotFoundException("Tournee introuvable"));
        if (tournee.getStatut() != StatutTournee.PLANIFIEE) {
            throw new ConflictException("Impossible de retirer une affectation d'une tournee " + tournee.getStatut());
        }

        ObjectId targetId = new ObjectId(affectationId);
        List<Affectation> existing = tournee.getAffectations() != null
                ? new ArrayList<>(tournee.getAffectations())
                : new ArrayList<>();
        boolean removed = existing.removeIf(a -> targetId.equals(a.getId()));
        if (!removed) {
            throw new ResourceNotFoundException("Affectation introuvable");
        }
        tournee.setAffectations(existing);
        Tournee saved = tourneeRepository.save(tournee);
        return toResponse(saved, collecteRepository.findByTourneeIdOrderByOrdrePassageAsc(saved.getId()));
    }

    public List<TourneeResponse> listerMesTournees(Boolean aujourdhui) {
        ObjectId chefId = currentUserService.getCurrentUserId(Role.CHEF_EQUIPE);
        List<Tournee> tournees = tourneeRepository.findByChefEquipeIdOrderByHeureDebutDesc(chefId);

        if (Boolean.TRUE.equals(aujourdhui)) {
            LocalDate today = LocalDate.now(ZoneOffset.UTC);
            Instant startOfDay = today.atStartOfDay(ZoneOffset.UTC).toInstant();
            Instant endOfDay = today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
            tournees = tournees.stream()
                    .filter(t -> t.getHeureDebut() != null && t.getHeureFin() != null
                            && t.getHeureDebut().isBefore(endOfDay)
                            && t.getHeureFin().isAfter(startOfDay))
                    .toList();
        }

        return tournees.stream()
                .map(t -> toResponse(t, collecteRepository.findByTourneeIdOrderByOrdrePassageAsc(t.getId())))
                .toList();
    }

    public TourneeResponse annulerTournee(String id) {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
        if (!ObjectId.isValid(id)) {
            throw new BusinessValidationException("Identifiant de tournee invalide");
        }
        Tournee tournee = tourneeRepository.findById(new ObjectId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Tournee introuvable"));

        if (tournee.getStatut() != StatutTournee.PLANIFIEE) {
            throw new ConflictException("Seule une tournee planifiee peut etre annulee");
        }

        tournee.setStatut(StatutTournee.ANNULEE);
        Tournee saved = tourneeRepository.save(tournee);

        List<Collecte> collectes = collecteRepository.findByTourneeIdOrderByOrdrePassageAsc(saved.getId());
        for (Collecte c : collectes) {
            c.setTourneeId(null);
            c.setOrdrePassage(null);
            c.setStatut(StatutCollecte.A_PLANIFIER);
        }
        collecteRepository.saveAll(collectes);

        return toResponse(saved, List.of());
    }

    public TourneeResponse demarrerTournee(String id) {
        ObjectId chefId = currentUserService.getCurrentUserId(Role.CHEF_EQUIPE);
        Tournee tournee = findOwnedTournee(id, chefId);

        if (tournee.getStatut() != StatutTournee.PLANIFIEE) {
            throw new ConflictException("Seule une tournee planifiee peut etre demarree");
        }

        tournee.setStatut(StatutTournee.DEMARREE);
        Tournee saved = tourneeRepository.save(tournee);

        List<Collecte> collectes = collecteRepository.findByTourneeIdOrderByOrdrePassageAsc(saved.getId());
        for (Collecte c : collectes) {
            if (c.getStatut() == StatutCollecte.PLANIFIEE) {
                c.setStatut(StatutCollecte.EN_COURS);
            }
        }
        List<Collecte> savedCollectes = collecteRepository.saveAll(collectes);
        return toResponse(saved, savedCollectes);
    }

    public TourneeResponse terminerTournee(String id) {
        ObjectId chefId = currentUserService.getCurrentUserId(Role.CHEF_EQUIPE);
        Tournee tournee = findOwnedTournee(id, chefId);

        if (tournee.getStatut() != StatutTournee.DEMARREE) {
            throw new ConflictException("Seule une tournee demarree peut etre terminee");
        }

        List<Collecte> collectes = collecteRepository.findByTourneeIdOrderByOrdrePassageAsc(savedId(tournee));
        double totalRecolte = 0.0;
        for (Collecte c : collectes) {
            if (c.getStatut() == StatutCollecte.EN_COURS || c.getStatut() == StatutCollecte.PLANIFIEE) {
                c.setStatut(StatutCollecte.TERMINEE);
                if (c.getDateReelle() == null) {
                    c.setDateReelle(Instant.now());
                }
            }
            if (c.getQuantiteRecoltee() != null) {
                totalRecolte += c.getQuantiteRecoltee();
            }
        }
        List<Collecte> savedCollectes = collecteRepository.saveAll(collectes);

        tournee.setStatut(StatutTournee.TERMINEE);
        tournee.setQuantiteTotale(totalRecolte);
        Tournee saved = tourneeRepository.save(tournee);
        return toResponse(saved, savedCollectes);
    }

    private ObjectId savedId(Tournee t) {
        return t.getId();
    }

    private Tournee findOwnedTournee(String rawId, ObjectId chefId) {
        if (!ObjectId.isValid(rawId)) {
            throw new BusinessValidationException("Identifiant de tournee invalide");
        }
        Tournee tournee = tourneeRepository.findById(new ObjectId(rawId))
                .orElseThrow(() -> new ResourceNotFoundException("Tournee introuvable"));
        if (tournee.getChefEquipe() == null || !chefId.equals(tournee.getChefEquipe().getId())) {
            throw new ForbiddenOperationException("Cette tournee ne vous est pas assignee");
        }
        return tournee;
    }

    public List<ChefEquipeOptionResponse> listerChefsEquipe() {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
        Query query = Query.query(Criteria.where("role").is(Role.CHEF_EQUIPE.name()).and("actif").ne(false));
        List<Document> docs = mongoTemplate.find(query, Document.class, "utilisateurs");
        if (docs.isEmpty()) {
            docs = mongoTemplate.find(query, Document.class, "users");
        }
        return docs.stream()
                .filter(d -> d.get("_id") instanceof ObjectId)
                .map(d -> new ChefEquipeOptionResponse(
                        ((ObjectId) d.get("_id")).toHexString(),
                        d.getString("nom") != null ? d.getString("nom") : "",
                        d.getString("prenom") != null ? d.getString("prenom") : "",
                        d.getString("email")
                ))
                .toList();
    }

    private RefUser loadChefEquipe(String rawId) {
        if (!ObjectId.isValid(rawId)) {
            throw new BusinessValidationException("Identifiant de chef d'equipe invalide");
        }
        ObjectId id = new ObjectId(rawId);
        Document doc = mongoTemplate.findOne(Query.query(Criteria.where("_id").is(id)), Document.class, "utilisateurs");
        if (doc == null) {
            doc = mongoTemplate.findOne(Query.query(Criteria.where("_id").is(id)), Document.class, "users");
        }
        if (doc == null) {
            throw new ResourceNotFoundException("Chef d'equipe introuvable");
        }
        if (!Role.CHEF_EQUIPE.name().equals(doc.getString("role"))) {
            throw new BusinessValidationException("L'utilisateur selectionne n'est pas un chef d'equipe");
        }
        return RefUser.builder()
                .id(id)
                .nom(doc.getString("nom") != null ? doc.getString("nom") : "Chef")
                .prenom(doc.getString("prenom") != null ? doc.getString("prenom") : "Equipe")
                .build();
    }

    private Pressoir loadPressoir(String rawId) {
        if (!ObjectId.isValid(rawId)) {
            throw new BusinessValidationException("Identifiant de pressoir invalide");
        }
        return pressoirRepository.findById(new ObjectId(rawId))
                .orElseThrow(() -> new ResourceNotFoundException("Pressoir introuvable"));
    }

    private List<Collecte> loadAndValidateCollectes(List<String> collecteIds) {
        List<Collecte> collectes = new ArrayList<>(collecteIds.size());
        for (String rawId : collecteIds) {
            if (!ObjectId.isValid(rawId)) {
                throw new BusinessValidationException("Identifiant de collecte invalide : " + rawId);
            }
            Collecte c = collecteRepository.findById(new ObjectId(rawId))
                    .orElseThrow(() -> new ResourceNotFoundException("Collecte introuvable : " + rawId));
            if (c.getStatut() != StatutCollecte.A_PLANIFIER) {
                throw new ConflictException("La collecte " + rawId + " n'est pas en statut A_PLANIFIER");
            }
            collectes.add(c);
        }
        return collectes;
    }

    private List<Affectation> buildAffectations(
            List<AffectationRequest> requests, Instant defaultDebut, Instant defaultFin, ObjectId rcId) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }
        List<Affectation> result = new ArrayList<>(requests.size());
        for (AffectationRequest req : requests) {
            result.add(createValidatedAffectation(req, defaultDebut, defaultFin, rcId, null));
        }
        return result;
    }

    private Affectation createValidatedAffectation(
            AffectationRequest req, Instant defaultDebut, Instant defaultFin, ObjectId actorId, ObjectId tourneeId) {
        if (!ObjectId.isValid(req.ressourceId())) {
            throw new BusinessValidationException("Identifiant de ressource invalide : " + req.ressourceId());
        }
        Ressource r = ressourceRepository.findById(new ObjectId(req.ressourceId()))
                .orElseThrow(() -> new ResourceNotFoundException("Ressource introuvable : " + req.ressourceId()));
        if (r.getEtat() != EtatRessource.DISPONIBLE) {
            throw new ConflictException("La ressource " + r.getCode() + " n'est pas disponible");
        }
        Instant debut = req.dateDebut() != null ? req.dateDebut() : defaultDebut;
        Instant fin = req.dateFin() != null ? req.dateFin() : defaultFin;
        if (!debut.isBefore(fin)) {
            throw new BusinessValidationException("La date de debut d'affectation doit preceder la date de fin");
        }

        DisponibiliteRessourceResponse dispo = ressourceService.verifierDisponibilite(
                req.ressourceId(), debut, fin, req.quantite(), tourneeId);
        if (!dispo.disponible()) {
            throw new ConflictException("Ressource " + r.getCode() + " indisponible : " + dispo.motif());
        }

        try {
            ressourceRepository.save(r);
        } catch (OptimisticLockingFailureException ex) {
            throw new ConflictException("Conflit d'acces concurrent sur la ressource " + r.getCode());
        }

        return Affectation.builder()
                .id(new ObjectId())
                .ressource(RefRessource.builder()
                        .id(r.getId())
                        .code(r.getCode())
                        .libelle(r.getLibelle())
                        .type(r.getType())
                        .build())
                .dateDebut(debut)
                .dateFin(fin)
                .quantite(req.quantite())
                .affecteParId(actorId)
                .build();
    }

    private String genererCodeUnique() {
        String datePart = LocalDate.now(ZoneOffset.UTC).format(DATE_FMT);
        for (int i = 0; i < 10; i++) {
            StringBuilder suffix = new StringBuilder(4);
            for (int j = 0; j < 4; j++) {
                suffix.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            String candidate = "TRN-" + datePart + "-" + suffix;
            if (!tourneeRepository.existsByCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Impossible de generer un code de tournee unique");
    }

    private TourneeResponse toResponse(Tournee t, List<Collecte> collectes) {
        List<AffectationResponse> affectationDtos = t.getAffectations() == null ? List.of()
                : t.getAffectations().stream()
                        .map(a -> new AffectationResponse(
                                a.getId() != null ? a.getId().toHexString() : null,
                                a.getRessource() == null ? null : new RefRessourceDto(
                                        a.getRessource().getId() != null ? a.getRessource().getId().toHexString() : null,
                                        a.getRessource().getCode(),
                                        a.getRessource().getLibelle(),
                                        a.getRessource().getType()
                                ),
                                a.getDateDebut(),
                                a.getDateFin(),
                                a.getQuantite()
                        ))
                        .toList();

        List<CollecteResponse> collecteDtos = collectes.stream()
                .map(c -> new CollecteResponse(
                        c.getId() != null ? c.getId().toHexString() : null,
                        c.getDatePrevue() != null ? c.getDatePrevue().atZone(ZoneOffset.UTC).toLocalDate() : null,
                        c.getDateReelle() != null ? c.getDateReelle().atZone(ZoneOffset.UTC).toLocalDate() : null,
                        c.getOrdrePassage(),
                        c.getUrgente(),
                        c.getQuantiteEstimee(),
                        c.getQuantiteRecoltee(),
                        c.getStatut(),
                        c.getAgriculteurId() != null ? c.getAgriculteurId().toHexString() : null,
                        c.getVerger() == null ? null : new RefVergerDto(
                                c.getVerger().getId() != null ? c.getVerger().getId().toHexString() : null,
                                c.getVerger().getCode(),
                                c.getVerger().getNom()
                        ),
                        c.getDemandeId() != null ? c.getDemandeId().toHexString() : null,
                        c.getAlerteId() != null ? c.getAlerteId().toHexString() : null,
                        c.getTourneeId() != null ? c.getTourneeId().toHexString() : null,
                        c.getSaisies() == null ? List.of() : c.getSaisies().stream()
                                .map(s -> new SaisieResponse(
                                        s.getId() != null ? s.getId().toHexString() : null,
                                        s.getDateSaisie(),
                                        s.getQuantite(),
                                        s.getStatutVerger(),
                                        s.getCommentaire(),
                                        s.getCorrigee()
                                ))
                                .toList()
                ))
                .toList();

        return new TourneeResponse(
                t.getId() != null ? t.getId().toHexString() : null,
                t.getCode(),
                t.getHeureDebut(),
                t.getHeureFin(),
                t.getStatut(),
                t.getQuantiteTotale(),
                t.getChefEquipe() == null ? null : new RefUserDto(
                        t.getChefEquipe().getId() != null ? t.getChefEquipe().getId().toHexString() : null,
                        t.getChefEquipe().getNom(),
                        t.getChefEquipe().getPrenom()
                ),
                t.getPlanifieParId() != null ? t.getPlanifieParId().toHexString() : null,
                t.getPressoir() == null ? null : new RefPressoirDto(
                        t.getPressoir().getId() != null ? t.getPressoir().getId().toHexString() : null,
                        t.getPressoir().getCode(),
                        t.getPressoir().getNom()
                ),
                affectationDtos,
                collecteDtos
        );
    }
}
