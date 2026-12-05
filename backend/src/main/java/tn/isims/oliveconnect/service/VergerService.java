package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.dto.LocalisationDto;
import tn.isims.oliveconnect.dto.ParcelleRequest;
import tn.isims.oliveconnect.dto.ParcelleResponse;
import tn.isims.oliveconnect.dto.RefVarieteDto;
import tn.isims.oliveconnect.dto.StatutVergerDto;
import tn.isims.oliveconnect.dto.VergerResponse;
import tn.isims.oliveconnect.dto.VergerCarteResponse;
import tn.isims.oliveconnect.dto.VergerCartePubliqueResponse;
import tn.isims.oliveconnect.dto.VergerSaveRequest;
import tn.isims.oliveconnect.dto.CarteEnvironsResponse;
import tn.isims.oliveconnect.entity.Parcelle;
import tn.isims.oliveconnect.entity.Alerte;
import tn.isims.oliveconnect.entity.ReleveMaturite;
import tn.isims.oliveconnect.entity.MaturiteVerger;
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

    public List<VergerCarteResponse> listerVergersPourCarte(int page, int size) {
        ObjectId userId = currentUserService.getCurrentUserId(Role.AGRICULTEUR, Role.RESPONSABLE_COLLECTE);
        boolean responsableCollecte;
        try {
            currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE);
            responsableCollecte = true;
        } catch (ForbiddenOperationException ex) {
            responsableCollecte = false;
        }
        Criteria criteria = Criteria.where("actif").is(true);
        if (!responsableCollecte) criteria = criteria.and("agriculteurId").is(userId);
        Query pageQuery = Query.query(criteria).with(Sort.by(Sort.Direction.ASC, "_id"))
                .skip((long) page * size).limit(size);
        List<Verger> vergers = mongoTemplate.find(pageQuery, Verger.class);
        List<ObjectId> sansMaturiteIntegree = vergers.stream()
                .filter(v -> v.getMaturite() == null)
                .map(Verger::getId)
                .toList();
        var latest = dernieresMaturites(sansMaturiteIntegree);
        return vergers.stream().map(v -> toCarteResponse(v, latest.get(v.getId()))).toList();
    }

    private VergerCarteResponse toCarteResponse(Verger v, ReleveMaturite latest) {
        MaturiteVerger current = v.getMaturite();
        StatutVergerDto statut = v.getStatut() == null ? null : new StatutVergerDto(
                v.getStatut().getValeur(), v.getStatut().getSource(),
                v.getStatut().getCampagne(), v.getStatut().getDate());
        List<String> varietes = v.getParcelles() == null ? List.of() : v.getParcelles().stream()
                .map(Parcelle::getVariete).filter(java.util.Objects::nonNull)
                .map(RefVariete::getNom).filter(java.util.Objects::nonNull).distinct().toList();
        return new VergerCarteResponse(
                v.getId() == null ? null : v.getId().toHexString(), v.getCode(), v.getNom(),
                v.getActif(), v.getAgriculteurId() == null ? null : v.getAgriculteurId().toHexString(),
                v.getLocalisation() == null ? null : new LocalisationDto(
                        v.getLocalisation().getX(), v.getLocalisation().getY()),
                varietes, v.getSuperficie(), v.getNbArbres(), statut, v.getRendementEstime(),
                latest != null ? latest.getNiveau() : current == null ? null : current.getNiveau(),
                latest != null ? latest.getDateReleve() : current == null ? null : current.getDateReleve());
    }

    public List<VergerCartePubliqueResponse> listerPositionsCartePublique(String statut, String variete) {
        Criteria criteria = Criteria.where("actif").is(true).and("localisation").exists(true);
        if (statut != null && !statut.isBlank()) criteria = criteria.and("statut.valeur").is(statut.trim());
        if (variete != null && !variete.isBlank()) {
            Criteria varietyMatch = new Criteria().orOperator(Criteria.where("code").is(variete.trim()), Criteria.where("nom").is(variete.trim()));
            List<ObjectId> varietyIds = mongoTemplate.find(Query.query(varietyMatch), Variete.class).stream().map(Variete::getId).toList();
            if (varietyIds.isEmpty()) return List.of();
            criteria = criteria.and("parcelles.variete._id").in(varietyIds);
        }
        Query query = Query.query(criteria).limit(5000);
        query.fields().include("localisation").include("statut").include("parcelles.variete.nom").include("maturite");
        List<Verger> vergers = mongoTemplate.find(query, Verger.class);
        List<ObjectId> missingMaturity = vergers.stream().filter(v -> v.getMaturite() == null).map(Verger::getId).toList();
        var latest = dernieresMaturites(missingMaturity);
        return vergers.stream()
                .filter(v -> v.getLocalisation() != null)
                .map(v -> {
                    List<String> names = v.getParcelles() == null ? List.of() : v.getParcelles().stream()
                            .map(Parcelle::getVariete).filter(java.util.Objects::nonNull)
                            .map(RefVariete::getNom).filter(java.util.Objects::nonNull).distinct().toList();
                    MaturiteVerger maturity = v.getMaturite();
                    ReleveMaturite recent = latest.get(v.getId());
                    return new VergerCartePubliqueResponse(
                            new LocalisationDto(v.getLocalisation().getX(), v.getLocalisation().getY()),
                            v.getStatut() == null || v.getStatut().getValeur() == null ? null : v.getStatut().getValeur().name(),
                            names, recent != null ? recent.getNiveau() : maturity == null ? null : maturity.getNiveau());
                })
                .toList();
    }

    public CarteEnvironsResponse listerEnvirons(double latitude, double longitude, double rayonKm) {
        ObjectId userId = currentUserService.getCurrentUserId(Role.AGRICULTEUR, Role.RESPONSABLE_COLLECTE);
        GeoJsonPoint centre = new GeoJsonPoint(longitude, latitude);
        double distanceMetres = rayonKm * 1000.0;
        Query meteoQuery = Query.query(Criteria.where("position").nearSphere(centre).maxDistance(distanceMetres))
                .with(Sort.by(Sort.Direction.DESC, "dateMesure")).limit(100);
        List<org.bson.Document> mesures = mongoTemplate.find(meteoQuery, org.bson.Document.class, "mesures_meteo");
        List<CarteEnvironsResponse.MeteoCarteResponse> meteo = mesures.stream().map(d -> {
            org.bson.Document p = d.get("position", org.bson.Document.class);
            List<?> coords = p == null ? List.of() : p.getList("coordinates", Object.class);
            LocalisationDto pos = coords.size() < 2 ? null : new LocalisationDto(
                    ((Number) coords.get(0)).doubleValue(), ((Number) coords.get(1)).doubleValue());
            return new CarteEnvironsResponse.MeteoCarteResponse(asInstant(d.get("dateMesure")), pos,
                    asDouble(d.get("temperature")), asDouble(d.get("pluviometrie")),
                    asDouble(d.get("vitesseVent")), d.getBoolean("prevision"));
        }).filter(java.util.Objects::nonNull).toList();
        Criteria alertCriteria = Criteria.where("position").nearSphere(centre).maxDistance(distanceMetres);
        try {
            currentUserService.getCurrentUserId(Role.AGRICULTEUR);
            alertCriteria = alertCriteria.and("agriculteurId").is(userId);
        } catch (ForbiddenOperationException ignored) { }
        Query alertQuery = Query.query(alertCriteria).with(Sort.by(Sort.Direction.DESC, "dateSignalement")).limit(100);
        List<Alerte> found = mongoTemplate.find(alertQuery, Alerte.class);
        List<CarteEnvironsResponse.AlerteCarteResponse> alertes = found.stream().map(a ->
                new CarteEnvironsResponse.AlerteCarteResponse(a.getType().name(),
                        a.getPosition() == null ? null : new LocalisationDto(a.getPosition().getX(), a.getPosition().getY()),
                        a.getUrgente(), a.getStatut().name(), a.getDateSignalement())).toList();
        return new CarteEnvironsResponse(meteo, alertes);
    }

    private java.util.Map<ObjectId, ReleveMaturite> dernieresMaturites(List<ObjectId> vergerIds) {
        if (vergerIds.isEmpty()) return java.util.Map.of();
        java.util.Map<ObjectId, ReleveMaturite> result = new java.util.HashMap<>();
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("vergerId").in(vergerIds)),
                Aggregation.sort(Sort.by(Sort.Direction.DESC, "dateReleve")),
                Aggregation.group("vergerId")
                        .first("niveau").as("niveau")
                        .first("dateReleve").as("dateReleve")
        );
        mongoTemplate.aggregate(aggregation, "releves_maturite", org.bson.Document.class)
                .getMappedResults().forEach(row -> {
                    Object rawId = row.get("_id");
                    Object rawDate = row.get("dateReleve");
                    Object rawNiveau = row.get("niveau");
                    if (rawId instanceof ObjectId id && rawNiveau instanceof Number niveau) {
                        ReleveMaturite latest = new ReleveMaturite();
                        latest.setVergerId(id);
                        latest.setNiveau(niveau.doubleValue());
                        if (rawDate instanceof java.util.Date date) latest.setDateReleve(date.toInstant());
                        else if (rawDate instanceof Instant instant) latest.setDateReleve(instant);
                        result.put(id, latest);
                    }
                });
        return result;
    }

    private Instant asInstant(Object value) {
        if (value instanceof java.util.Date d) return d.toInstant();
        return value instanceof Instant instant ? instant : null;
    }

    private Double asDouble(Object value) { return value instanceof Number number ? number.doubleValue() : null; }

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

    private VergerResponse toResponse(Verger v) { return toResponse(v, null); }

    private VergerResponse toResponse(Verger v, ReleveMaturite maturite) {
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
                v.getRendementEstime(),
                maturite != null ? maturite.getNiveau() : v.getMaturite() == null ? null : v.getMaturite().getNiveau(),
                maturite != null ? maturite.getDateReleve() : v.getMaturite() == null ? null : v.getMaturite().getDateReleve()
        );
    }
}
