package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.dto.BenneAttendueResponse;
import tn.isims.oliveconnect.dto.ReceptionPressoirRequest;
import tn.isims.oliveconnect.dto.ReceptionPressoirResponse;
import tn.isims.oliveconnect.entity.Affectation;
import tn.isims.oliveconnect.entity.RefBenne;
import tn.isims.oliveconnect.entity.RefPressoir;
import tn.isims.oliveconnect.entity.RefRessource;
import tn.isims.oliveconnect.entity.ReceptionPressoir;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.StatutTournee;
import tn.isims.oliveconnect.entity.Tournee;
import tn.isims.oliveconnect.entity.TypeNotification;
import tn.isims.oliveconnect.entity.TypeRessource;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ConflictException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReceptionPressoirService {

    private static final double SEUIL_ECART_IMPORTANT = 0.10;

    private final MongoTemplate mongo;
    private final CurrentUserService currentUser;
    private final NotificationService notificationService;

    public List<BenneAttendueResponse> listerBennesAttendues() {
        ObjectId pressoirId = pressoirAssigne();
        List<BenneAttendueResponse> result = new ArrayList<>();

        Query tourneesQuery = Query.query(Criteria.where("pressoir._id").is(pressoirId)
                .and("statut").in(StatutTournee.DEMARREE, StatutTournee.TERMINEE))
                .with(Sort.by(Sort.Direction.DESC, "heureDebut"));
        List<Document> tournees = mongo.find(tourneesQuery, Document.class, "tournees");
        int nombreAffectations = 0;
        int nombreBennesAffectees = 0;
        int nombreRessourcesChargees = 0;
        int nombreReceptionsExistantes = 0;
        for (Document tournee : tournees) {
            ObjectId tourneeId = objectId(tournee.get("_id"));
            if (tourneeId == null) continue;
            Object rawAffectations = tournee.get("affectations");
            if (!(rawAffectations instanceof List<?> affectations)) continue;
            nombreAffectations += affectations.size();
            for (Object rawAffectation : affectations) {
                if (!(rawAffectation instanceof Document affectation)) continue;
                Object rawRessource = affectation.get("ressource");
                if (!(rawRessource instanceof Document ressource)
                        || !TypeRessource.BENNE.name().equals(ressource.getString("type"))) continue;
                ObjectId benneId = objectId(ressource.get("_id"));
                if (benneId == null) continue;
                nombreBennesAffectees++;
                RessourceBenne benne = chargerBenne(benneId);
                if (benne == null) continue;
                nombreRessourcesChargees++;
                if (receptionExiste(tourneeId, benne.id())) {
                    nombreReceptionsExistantes++;
                    continue;
                }
                result.add(new BenneAttendueResponse(
                        tourneeId.toHexString(), tournee.getString("code"), benne.id().toHexString(),
                        benne.code(), benne.capaciteMax()));
            }
        }
        log.info("Bennes attendues: base={}, pressoirId={}, tournees={}, affectations={}, bennesAffectees={}, ressourcesChargees={}, receptionsExistantes={}, resultats={}",
                mongo.getDb().getName(), pressoirId, tournees.size(), nombreAffectations,
                nombreBennesAffectees, nombreRessourcesChargees, nombreReceptionsExistantes, result.size());
        return result;
    }

    public List<ReceptionPressoirResponse> listerReceptions() {
        ObjectId pressoirId = pressoirAssigne();
        Query query = Query.query(Criteria.where("pressoir._id").is(pressoirId))
                .with(Sort.by(Sort.Direction.DESC, "dateReception"));
        return mongo.find(query, ReceptionPressoir.class).stream().map(this::toResponse).toList();
    }

    public ReceptionPressoirResponse enregistrer(ReceptionPressoirRequest request) {
        ObjectId utilisateurId = currentUser.getCurrentUserId(Role.RESPONSABLE_PRESSOIR);
        ObjectId pressoirId = pressoirAssigne();
        ObjectId tourneeId = new ObjectId(request.tourneeId());
        ObjectId benneId = new ObjectId(request.benneId());

        Tournee tournee = mongo.findById(tourneeId, Tournee.class);
        if (tournee == null || !appartientAuPressoir(tournee.getPressoir(), pressoirId)) {
            throw new ResourceNotFoundException("Tournee introuvable pour votre pressoir");
        }
        if (tournee.getStatut() != StatutTournee.DEMARREE && tournee.getStatut() != StatutTournee.TERMINEE) {
            throw new BusinessValidationException("La reception est disponible apres le demarrage de la tournee");
        }
        boolean benneAffectee = tournee.getAffectations() != null && tournee.getAffectations().stream()
                .map(Affectation::getRessource)
                .filter(ref -> ref != null && ref.getType() == TypeRessource.BENNE)
                .anyMatch(ref -> benneId.equals(ref.getId()));
        if (!benneAffectee) {
            throw new BusinessValidationException("Cette benne n'est pas affectee a la tournee choisie");
        }
        RessourceBenne benne = chargerBenne(benneId);
        if (benne == null || benne.capaciteMax() <= 0) {
            throw new ResourceNotFoundException("Benne ou capacite maximale introuvable");
        }
        if (request.quantiteChargee() > benne.capaciteMax()) {
            throw new BusinessValidationException("La quantité déclarée dépasse la capacité maximale de la benne");
        }
        if (receptionExiste(tourneeId, benneId)) {
            throw new ConflictException("Une reception existe deja pour cette benne et cette tournee");
        }

        double ecart = request.poidsNet() - request.quantiteChargee();
        boolean ecartImportant = Math.abs(ecart) / request.quantiteChargee() > SEUIL_ECART_IMPORTANT;
        RefPressoir pressoirRef = tournee.getPressoir();
        ReceptionPressoir reception = new ReceptionPressoir();
        reception.setDateReception(Instant.now());
        reception.setPoidsNet(request.poidsNet());
        reception.setQuantiteChargee(request.quantiteChargee());
        reception.setQualite(request.qualite());
        reception.setAcidite(request.acidite());
        reception.setTauxRemplissage(request.quantiteChargee() / benne.capaciteMax());
        reception.setEcartDeclare(ecart);
        reception.setConfirmee(true);
        reception.setTourneeId(tourneeId.toHexString());
        reception.setBenne(new RefBenne(benneId.toHexString(), benne.code(), benne.capaciteMax()));
        reception.setPressoir(pressoirRef);
        reception.setEnregistreParId(utilisateurId.toHexString());

        ReceptionPressoir saved = mongo.save(reception);
        if (ecartImportant) {
            notificationService.notifier(tournee.getPlanifieParId(), TypeNotification.RECEPTION,
                    "Ecart de pese important pour la benne " + benne.code() + " de la tournee " + tournee.getCode(),
                    "receptions_pressoir", new ObjectId(saved.getId()));
        }
        return toResponse(saved);
    }

    private boolean receptionExiste(ObjectId tourneeId, ObjectId benneId) {
        Query query = Query.query(Criteria.where("tourneeId").is(tourneeId)
                .and("benne._id").is(benneId));
        return mongo.exists(query, ReceptionPressoir.class);
    }

    private RessourceBenne chargerBenne(ObjectId id) {
        Document doc = mongo.findById(id, Document.class, "ressources");
        if (doc == null || !TypeRessource.BENNE.name().equals(doc.getString("type"))) return null;
        Number capacity = doc.get("capaciteMax", Number.class);
        if (capacity == null) return null;
        String code = doc.getString("code");
        return new RessourceBenne(id, code == null ? "Benne" : code, capacity.doubleValue());
    }

    private ObjectId objectId(Object value) {
        if (value instanceof ObjectId id) return id;
        if (value instanceof String id && ObjectId.isValid(id)) return new ObjectId(id);
        return null;
    }

    private ObjectId pressoirAssigne() {
        ObjectId userId = currentUser.getCurrentUserId(Role.RESPONSABLE_PRESSOIR);
        Document user = mongo.findById(userId, Document.class, "utilisateurs");
        Object raw = user == null ? null : user.get("pressoirId");
        if (raw instanceof ObjectId id) return id;
        if (raw instanceof String value && ObjectId.isValid(value)) return new ObjectId(value);
        throw new ResourceNotFoundException("Aucun pressoir n'est associe a ce compte");
    }

    private boolean appartientAuPressoir(RefPressoir ref, ObjectId pressoirId) {
        return ref != null && pressoirId.equals(ref.getId());
    }

    private ReceptionPressoirResponse toResponse(ReceptionPressoir r) {
        String codeTournee = null;
        if (r.getTourneeId() != null && ObjectId.isValid(r.getTourneeId())) {
            Tournee tournee = mongo.findById(new ObjectId(r.getTourneeId()), Tournee.class);
            codeTournee = tournee == null ? null : tournee.getCode();
        }
        double ecart = r.getEcartDeclare() == null ? 0 : r.getEcartDeclare();
        double chargee = r.getQuantiteChargee();
        boolean important = chargee > 0 && Math.abs(ecart) / chargee > SEUIL_ECART_IMPORTANT;
        return new ReceptionPressoirResponse(
                r.getId(), r.getTourneeId(), codeTournee,
                r.getBenne() == null ? null : r.getBenne().getCode(), r.getDateReception(),
                r.getPoidsNet(), chargee, r.getQualite(), r.getAcidite(),
                r.getTauxRemplissage(), r.getEcartDeclare(), important);
    }

    private record RessourceBenne(ObjectId id, String code, double capaciteMax) {}
}
