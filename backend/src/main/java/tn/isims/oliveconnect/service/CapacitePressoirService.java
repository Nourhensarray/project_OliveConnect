package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.dto.CapacitePressoirRequest;
import tn.isims.oliveconnect.dto.CapacitePressoirResponse;
import tn.isims.oliveconnect.entity.CapacitePressoir;
import tn.isims.oliveconnect.entity.Pressoir;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;
import java.time.Instant;
import java.util.List;

@Service @RequiredArgsConstructor
public class CapacitePressoirService {
    private final MongoTemplate mongo;
    private final CurrentUserService currentUser;

    public List<CapacitePressoirResponse> lister() {
        ObjectId pressoirId = pressoirAssigne();
        return mongo.find(Query.query(Criteria.where("pressoirId").is(pressoirId))
                .with(Sort.by(Sort.Direction.DESC,"dateApplication")), CapacitePressoir.class)
                .stream().map(this::response).toList();
    }

    public CapacitePressoirResponse enregistrer(CapacitePressoirRequest request) {
        ObjectId pressoirId = pressoirAssigne();
        Pressoir pressoir = mongo.findById(pressoirId, Pressoir.class);
        if (pressoir == null || pressoir.getCapaciteJournaliere() == null) {
            throw new ResourceNotFoundException("Capacité journalière du pressoir introuvable");
        }
        if (request.capaciteDisponible() > pressoir.getCapaciteJournaliere()) {
            throw new tn.isims.oliveconnect.exception.BusinessValidationException(
                    "La capacité disponible ne peut pas dépasser la capacité journalière du pressoir ("
                            + pressoir.getCapaciteJournaliere() + " kg)");
        }
        Query query = Query.query(Criteria.where("pressoirId").is(pressoirId).and("dateApplication").is(request.dateApplication()));
        Update update = new Update().set("dateMaj", Instant.now()).set("capaciteDisponible", request.capaciteDisponible())
                .set("source", "SAISIE_MANUELLE").setOnInsert("pressoirId", pressoirId).setOnInsert("dateApplication", request.dateApplication());
        CapacitePressoir saved = mongo.findAndModify(query, update, org.springframework.data.mongodb.core.FindAndModifyOptions.options().upsert(true).returnNew(true), CapacitePressoir.class);
        return response(saved);
    }

    private ObjectId pressoirAssigne() {
        ObjectId userId = currentUser.getCurrentUserId(Role.RESPONSABLE_PRESSOIR);
        Document user = mongo.findById(userId, Document.class, "utilisateurs");
        Object raw = user == null ? null : user.get("pressoirId");
        if (raw instanceof ObjectId id) return id;
        if (raw instanceof String s && ObjectId.isValid(s)) return new ObjectId(s);
        throw new ResourceNotFoundException("Aucun pressoir n'est associé à ce compte");
    }

    private CapacitePressoirResponse response(CapacitePressoir c) {
        return new CapacitePressoirResponse(c.getId().toHexString(), c.getPressoirId().toHexString(),
                c.getDateApplication(), c.getDateMaj(), c.getCapaciteDisponible(), c.getSource());
    }
}
