package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.dto.CalendrierSlotResponse;
import tn.isims.oliveconnect.dto.DisponibiliteRessourceResponse;
import tn.isims.oliveconnect.dto.RessourceResponse;
import tn.isims.oliveconnect.dto.RessourceSaveRequest;
import tn.isims.oliveconnect.entity.Affectation;
import tn.isims.oliveconnect.entity.EtatRessource;
import tn.isims.oliveconnect.entity.Ressource;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.StatutTournee;
import tn.isims.oliveconnect.entity.Tournee;
import tn.isims.oliveconnect.entity.TypeRessource;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ConflictException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;
import tn.isims.oliveconnect.repository.RessourceRepository;
import tn.isims.oliveconnect.repository.TourneeRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RessourceService {

    private final RessourceRepository ressourceRepository;
    private final TourneeRepository tourneeRepository;
    private final CurrentUserService currentUserService;

    public List<RessourceResponse> listerRessources(EtatRessource etat, TypeRessource type) {
        List<Ressource> list = etat != null
                ? ressourceRepository.findByEtatOrderByTypeAscCodeAsc(etat)
                : ressourceRepository.findAllByOrderByTypeAscCodeAsc();
        if (type != null) {
            list = list.stream().filter(r -> r.getType() == type).toList();
        }
        return list.stream().map(this::toResponse).toList();
    }

    public RessourceResponse creerRessource(RessourceSaveRequest request) {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_LOGISTIQUE);
        String code = request.code().trim();
        if (ressourceRepository.existsByCode(code)) {
            throw new ConflictException("Une ressource avec ce code existe deja : " + code);
        }

        validatePolymorphicFields(request);

        Ressource ressource = Ressource.builder()
                .type(request.type())
                .code(code)
                .libelle(request.libelle().trim())
                .etat(request.etat() != null ? request.etat() : EtatRessource.DISPONIBLE)
                .build();
        applyTypeSpecificFields(ressource, request);

        return toResponse(ressourceRepository.save(ressource));
    }

    public RessourceResponse modifierRessource(String id, RessourceSaveRequest request) {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_LOGISTIQUE);
        Ressource ressource = findById(id);

        if (ressource.getEtat() == EtatRessource.HORS_SERVICE) {
            throw new ConflictException("Impossible de modifier une ressource hors service");
        }
        String code = request.code().trim();
        if (ressourceRepository.existsByCodeAndIdNot(code, ressource.getId())) {
            throw new ConflictException("Une ressource avec ce code existe deja : " + code);
        }

        validatePolymorphicFields(request);
        clearTypeSpecificFields(ressource);
        ressource.setType(request.type());
        ressource.setCode(code);
        ressource.setLibelle(request.libelle().trim());
        if (request.etat() != null) {
            ressource.setEtat(request.etat());
        }
        applyTypeSpecificFields(ressource, request);

        return toResponse(ressourceRepository.save(ressource));
    }

    public RessourceResponse annulerRessource(String id) {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_LOGISTIQUE);
        Ressource ressource = findById(id);
        if (ressource.getEtat() == EtatRessource.HORS_SERVICE) {
            throw new ConflictException("Cette ressource est deja hors service");
        }
        ressource.setEtat(EtatRessource.HORS_SERVICE);
        return toResponse(ressourceRepository.save(ressource));
    }

    public List<CalendrierSlotResponse> consulterCalendrier(String id, Instant debut, Instant fin) {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_LOGISTIQUE, Role.RESPONSABLE_COLLECTE);
        Ressource ressource = findById(id);
        return findAffectations(ressource.getId(), debut, fin, null, false);
    }

    public DisponibiliteRessourceResponse verifierDisponibilite(
            String id, Instant debut, Instant fin, Integer quantite, ObjectId excludeTourneeId) {
        currentUserService.getCurrentUserId(Role.RESPONSABLE_LOGISTIQUE, Role.RESPONSABLE_COLLECTE);
        if (debut == null || fin == null || !debut.isBefore(fin)) {
            throw new BusinessValidationException("Le creneau [debut, fin] est invalide");
        }
        int qteDemandee = quantite != null ? quantite : 1;
        if (qteDemandee < 1) {
            throw new BusinessValidationException("La quantite doit etre au moins 1");
        }

        Ressource ressource = findById(id);
        if (ressource.getEtat() != EtatRessource.DISPONIBLE) {
            return new DisponibiliteRessourceResponse(
                    ressource.getId().toHexString(),
                    false,
                    "Ressource en etat " + ressource.getEtat(),
                    List.of()
            );
        }

        List<CalendrierSlotResponse> conflits = findAffectations(
                ressource.getId(), debut, fin, excludeTourneeId, true);

        if (ressource.getType() == TypeRessource.MATERIEL) {
            int stock = ressource.getQuantiteStock() != null ? ressource.getQuantiteStock() : 0;
            int utilise = conflits.stream()
                    .mapToInt(c -> c.quantite() != null ? c.quantite() : 0)
                    .sum();
            if (utilise + qteDemandee > stock) {
                return new DisponibiliteRessourceResponse(
                        ressource.getId().toHexString(),
                        false,
                        String.format("Stock insuffisant (%d disponibles sur %d)", Math.max(0, stock - utilise), stock),
                        conflits
                );
            }
            return new DisponibiliteRessourceResponse(ressource.getId().toHexString(), true, null, List.of());
        }

        if (!conflits.isEmpty()) {
            return new DisponibiliteRessourceResponse(
                    ressource.getId().toHexString(),
                    false,
                    "Conflit de calendrier sur ce creneau",
                    conflits
            );
        }
        return new DisponibiliteRessourceResponse(ressource.getId().toHexString(), true, null, List.of());
    }

    private List<CalendrierSlotResponse> findAffectations(
            ObjectId ressourceId, Instant debut, Instant fin, ObjectId excludeTourneeId, boolean onlyActiveTournees) {
        List<Tournee> tournees = tourneeRepository.findAllByOrderByHeureDebutDesc();
        List<CalendrierSlotResponse> slots = new ArrayList<>();
        for (Tournee t : tournees) {
            if (excludeTourneeId != null && excludeTourneeId.equals(t.getId())) {
                continue;
            }
            if (onlyActiveTournees
                    && t.getStatut() != StatutTournee.PLANIFIEE
                    && t.getStatut() != StatutTournee.DEMARREE) {
                continue;
            }
            if (!onlyActiveTournees && t.getStatut() == StatutTournee.ANNULEE) {
                continue;
            }
            if (t.getAffectations() == null) {
                continue;
            }
            for (Affectation a : t.getAffectations()) {
                if (a.getRessource() == null || !ressourceId.equals(a.getRessource().getId())) {
                    continue;
                }
                if (debut != null && a.getDateFin() != null && !a.getDateFin().isAfter(debut)) {
                    continue;
                }
                if (fin != null && a.getDateDebut() != null && !a.getDateDebut().isBefore(fin)) {
                    continue;
                }
                slots.add(new CalendrierSlotResponse(
                        a.getId() != null ? a.getId().toHexString() : null,
                        t.getId() != null ? t.getId().toHexString() : null,
                        t.getCode(),
                        t.getStatut(),
                        a.getDateDebut(),
                        a.getDateFin(),
                        a.getQuantite()
                ));
            }
        }
        slots.sort(Comparator.comparing(CalendrierSlotResponse::dateDebut, Comparator.nullsLast(Comparator.naturalOrder())));
        return slots;
    }

    private Ressource findById(String rawId) {
        if (!ObjectId.isValid(rawId)) {
            throw new BusinessValidationException("Identifiant de ressource invalide");
        }
        return ressourceRepository.findById(new ObjectId(rawId))
                .orElseThrow(() -> new ResourceNotFoundException("Ressource introuvable"));
    }

    private void validatePolymorphicFields(RessourceSaveRequest req) {
        switch (req.type()) {
            case OUVRIER -> {
                if (isBlank(req.nom()) || isBlank(req.prenom())) {
                    throw new BusinessValidationException("Le nom et le prenom sont obligatoires pour un ouvrier");
                }
            }
            case TRACTEUR -> {
                if (isBlank(req.immatriculation())) {
                    throw new BusinessValidationException("L'immatriculation est obligatoire pour un tracteur");
                }
                if (req.capaciteTraction() != null && req.capaciteTraction() < 0) {
                    throw new BusinessValidationException("La capacite de traction doit etre positive ou nulle");
                }
            }
            case BENNE -> {
                if (req.capaciteMax() == null || req.capaciteMax() <= 0) {
                    throw new BusinessValidationException("La capacite maximale doit etre strictement positive");
                }
                double charge = req.chargeActuelle() != null ? req.chargeActuelle() : 0.0;
                if (charge < 0 || charge > req.capaciteMax()) {
                    throw new BusinessValidationException("La charge actuelle doit etre comprise entre 0 et la capacite maximale");
                }
            }
            case MATERIEL -> {
                if (req.typeMateriel() == null || req.quantiteStock() == null || req.quantiteStock() < 0) {
                    throw new BusinessValidationException("Le type de materiel et la quantite en stock (>= 0) sont obligatoires");
                }
                if (req.seuilApprovisionnement() != null && req.seuilApprovisionnement() < 0) {
                    throw new BusinessValidationException("Le seuil d'approvisionnement doit etre positif ou nul");
                }
            }
        }
    }

    private void clearTypeSpecificFields(Ressource r) {
        r.setNom(null);
        r.setPrenom(null);
        r.setTelephone(null);
        r.setSpecialite(null);
        r.setImmatriculation(null);
        r.setCapaciteTraction(null);
        r.setCapaciteMax(null);
        r.setChargeActuelle(null);
        r.setTypeMateriel(null);
        r.setQuantiteStock(null);
        r.setSeuilApprovisionnement(null);
    }

    private void applyTypeSpecificFields(Ressource r, RessourceSaveRequest req) {
        switch (req.type()) {
            case OUVRIER -> {
                r.setNom(req.nom().trim());
                r.setPrenom(req.prenom().trim());
                r.setTelephone(normalizeBlank(req.telephone()));
                r.setSpecialite(normalizeBlank(req.specialite()));
            }
            case TRACTEUR -> {
                r.setImmatriculation(req.immatriculation().trim());
                r.setCapaciteTraction(req.capaciteTraction());
            }
            case BENNE -> {
                r.setCapaciteMax(req.capaciteMax());
                r.setChargeActuelle(req.chargeActuelle() != null ? req.chargeActuelle() : 0.0);
            }
            case MATERIEL -> {
                r.setTypeMateriel(req.typeMateriel());
                r.setQuantiteStock(req.quantiteStock());
                r.setSeuilApprovisionnement(req.seuilApprovisionnement());
            }
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private String normalizeBlank(String s) {
        return isBlank(s) ? null : s.trim();
    }

    private RessourceResponse toResponse(Ressource r) {
        return new RessourceResponse(
                r.getId() != null ? r.getId().toHexString() : null,
                r.getType(),
                r.getCode(),
                r.getLibelle(),
                r.getEtat(),
                r.getNom(),
                r.getPrenom(),
                r.getTelephone(),
                r.getSpecialite(),
                r.getImmatriculation(),
                r.getCapaciteTraction(),
                r.getCapaciteMax(),
                r.getChargeActuelle(),
                r.getTypeMateriel(),
                r.getQuantiteStock(),
                r.getSeuilApprovisionnement()
        );
    }
}
