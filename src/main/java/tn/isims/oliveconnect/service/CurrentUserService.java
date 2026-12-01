package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.exception.ForbiddenOperationException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private static final String COLLECTION_UTILISATEURS = "utilisateurs";
    private static final String COLLECTION_USERS_FALLBACK = "users";

    private final MongoTemplate mongoTemplate;

    public ObjectId getCurrentUserId(Role... allowedRoles) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new ForbiddenOperationException("Utilisateur non authentifie");
        }

        if (allowedRoles != null && allowedRoles.length > 0 && !hasAnySecurityRole(auth, allowedRoles)) {
            throw new ForbiddenOperationException("Acces refuse pour ce role");
        }

        Document userDoc = findUserDocument(auth.getName());
        if (userDoc == null) {
            throw new ResourceNotFoundException("Utilisateur connecte introuvable : " + auth.getName());
        }

        Boolean actif = userDoc.getBoolean("actif");
        if (Boolean.FALSE.equals(actif)) {
            throw new ForbiddenOperationException("Compte utilisateur desactive");
        }

        String dbRole = userDoc.getString("role");
        if (allowedRoles != null && allowedRoles.length > 0 && dbRole != null) {
            Set<String> allowed = Arrays.stream(allowedRoles).map(Enum::name).collect(Collectors.toSet());
            if (!allowed.contains(dbRole)) {
                throw new ForbiddenOperationException("Role utilisateur insuffisant");
            }
        }

        Object rawId = userDoc.get("_id");
        if (rawId instanceof ObjectId objectId) {
            return objectId;
        }
        if (rawId instanceof String strId && ObjectId.isValid(strId)) {
            return new ObjectId(strId);
        }
        throw new IllegalStateException("Identifiant utilisateur invalide");
    }

    public List<ObjectId> findActiveUserIdsByRole(Role role) {
        Query query = Query.query(Criteria.where("role").is(role.name()).and("actif").is(true));
        List<Document> docs = mongoTemplate.find(query, Document.class, COLLECTION_UTILISATEURS);
        if (docs.isEmpty()) {
            docs = mongoTemplate.find(query, Document.class, COLLECTION_USERS_FALLBACK);
        }
        return docs.stream()
                .map(doc -> doc.get("_id"))
                .filter(ObjectId.class::isInstance)
                .map(ObjectId.class::cast)
                .toList();
    }

    private Document findUserDocument(String principalName) {
        Query byEmail = Query.query(Criteria.where("email").is(principalName));
        Document doc = mongoTemplate.findOne(byEmail, Document.class, COLLECTION_UTILISATEURS);
        if (doc != null) {
            return doc;
        }
        if (ObjectId.isValid(principalName)) {
            Query byId = Query.query(Criteria.where("_id").is(new ObjectId(principalName)));
            doc = mongoTemplate.findOne(byId, Document.class, COLLECTION_UTILISATEURS);
            if (doc != null) {
                return doc;
            }
        }
        doc = mongoTemplate.findOne(byEmail, Document.class, COLLECTION_USERS_FALLBACK);
        if (doc == null && ObjectId.isValid(principalName)) {
            doc = mongoTemplate.findOne(
                    Query.query(Criteria.where("_id").is(new ObjectId(principalName))),
                    Document.class,
                    COLLECTION_USERS_FALLBACK
            );
        }
        return doc;
    }

    private boolean hasAnySecurityRole(Authentication auth, Role[] allowedRoles) {
        Set<String> authorities = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        if (authorities.isEmpty()) {
            return true;
        }
        for (Role role : allowedRoles) {
            if (authorities.contains(role.name()) || authorities.contains("ROLE_" + role.name())) {
                return true;
            }
        }
        return false;
    }
}
