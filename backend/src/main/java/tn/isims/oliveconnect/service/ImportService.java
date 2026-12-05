package tn.isims.oliveconnect.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.mongodb.MongoBulkWriteException;
import com.mongodb.client.model.BulkWriteOptions;
import com.mongodb.client.model.UpdateOneModel;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.WriteModel;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.entity.CibleImport;
import tn.isims.oliveconnect.entity.ImportExecution;
import tn.isims.oliveconnect.entity.ParametreImport;
import tn.isims.oliveconnect.entity.RejetImport;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ImportService {
    private final MongoTemplate mongo;
    private final ObjectMapper mapper;
    private final CurrentUserService currentUser;
    @Value("${app.import.directory:./data/imports}") private String configuredDirectory;
    @Value("${app.import.max-file-size-bytes:104857600}") private long maxFileBytes;
    @Value("${app.import.batch-size:500}") private int batchSize;
    @Value("${app.import.scheduler-enabled:true}") private boolean schedulerEnabled;

    public List<String> listFiles() {
        try {
            Path dir = importDirectory();
            Files.createDirectories(dir);
            try (var files = Files.list(dir)) {
                return files.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
                        .map(p -> p.getFileName().toString()).filter(n -> n.toLowerCase(Locale.ROOT).endsWith(".json"))
                        .sorted().toList();
            }
        } catch (IOException e) { throw new BusinessValidationException("Dossier d'import indisponible"); }
    }

    public List<ImportExecution> history() {
        return mongo.find(new Query().with(Sort.by(Sort.Direction.DESC, "dateExecution")).limit(100), ImportExecution.class);
    }

    public List<RejetImport> rejects(String rawId) {
        ObjectId id = parseId(rawId);
        return mongo.find(Query.query(Criteria.where("importId").is(id)).with(Sort.by(Sort.Direction.ASC, "ligne")), RejetImport.class);
    }

    public ImportExecution run(CibleImport target, String fileName) {
        ParametreImport parameter = parameter(target);
        Path file;
        try { file = resolveFile(fileName); }
        catch (RuntimeException e) {
            ImportExecution execution = newExecution(parameter, String.valueOf(fileName), 0, 1, "ECHEC");
            saveReject(execution, 0, safeMessage(e), "");
            return execution;
        }
        List<JsonNode> rows;
        try {
            if (Files.size(file) > maxFileBytes) throw new IOException("Fichier supérieur à la taille maximale autorisée");
            JsonNode root = mapper.readTree(file.toFile());
            if (root == null || !root.isArray()) throw new IOException("Le fichier doit contenir un tableau JSON d'objets");
            rows = new ArrayList<>(); root.forEach(rows::add);
        } catch (Exception e) {
            ImportExecution execution = newExecution(parameter, fileName, 0, 1, "ECHEC");
            saveReject(execution, 0, safeMessage(e), "");
            return execution;
        }
        return importRows(parameter, target, fileName, rows, false);
    }

    public ImportExecution manual(CibleImport target, JsonNode row) {
        if (!Set.of(CibleImport.MATURITE, CibleImport.METEO, CibleImport.CAPACITE).contains(target))
            throw new BusinessValidationException("La saisie manuelle concerne la météo, la maturité ou la capacité");
        if (row == null || !row.isObject()) throw new BusinessValidationException("Une seule ligne JSON objet est attendue");
        if (target == CibleImport.CAPACITE) {
            currentUser.getCurrentUserId(tn.isims.oliveconnect.entity.Role.ADMINISTRATEUR);
        }
        ParametreImport p = mongo.findOne(Query.query(Criteria.where("entiteCible").is(target)), ParametreImport.class);
        if (p == null) {
            p = new ParametreImport(); p.setEntiteCible(target); p.setPeriodicite("0 0 2 * * *"); p.setActif(false);
            p = mongo.insert(p, "parametres_import");
        }
        return importRows(p, target, "SAISIE_MANUELLE", List.of(row), true);
    }

    public ImportExecution manualLogistique(CibleImport target, JsonNode row) {
        currentUser.getCurrentUserId(tn.isims.oliveconnect.entity.Role.RESPONSABLE_LOGISTIQUE);
        if (!Set.of(CibleImport.MATURITE, CibleImport.METEO).contains(target))
            throw new BusinessValidationException("Le responsable logistique peut saisir uniquement la maturité et la météo");
        return manual(target, row);
    }

    public ParametreImport configure(CibleImport target, String fileName, String cron, boolean active) {
        if (cron == null || !CronExpression.isValidExpression(cron)) throw new BusinessValidationException("Expression cron invalide");
        resolveFile(fileName);
        ParametreImport p = parameter(target);
        p.setFichier(fileName);
        p.setPeriodicite(cron);
        p.setActif(active);
        p.setConfigureParId(currentUser.getCurrentUserId(tn.isims.oliveconnect.entity.Role.ADMINISTRATEUR));
        return mongo.save(p);
    }

    @Scheduled(fixedDelayString = "${app.import.scheduler-refresh-ms:60000}")
    public void runDueImports() {
        if (!schedulerEnabled) return;
        Instant now = Instant.now();
        for (ParametreImport p : mongo.findAll(ParametreImport.class)) {
            if (!p.isActif() || p.getPeriodicite() == null || p.getPeriodicite().isBlank()) continue;
            try {
                CronExpression cron = CronExpression.parse(p.getPeriodicite());
                Instant reference = p.getDerniereExecution() == null ? now.minusSeconds(60) : p.getDerniereExecution();
                Instant due = cron.next(reference.atZone(ZoneOffset.UTC)).toInstant();
                if (!due.isAfter(now)) {
                    p.setDerniereExecution(now); mongo.save(p);
                    try { run(p.getEntiteCible(), p.getFichier()); }
                    catch (RuntimeException ignored) { /* l'exécution manuelle/suivante reste disponible */ }
                }
            } catch (RuntimeException ignored) { /* un paramètre invalide ne bloque pas les autres cibles */ }
        }
    }

    private ImportExecution importRows(ParametreImport p, CibleImport target, String file, List<JsonNode> rows, boolean manual) {
        ImportExecution execution = newExecution(p, file, rows.size(), 0, "SUCCES");
        List<RejetImport> rejects = new ArrayList<>();
        int accepted = 0;
        for (int start = 0; start < rows.size(); start += Math.max(1, batchSize)) {
            List<JsonNode> batch = rows.subList(start, Math.min(rows.size(), start + Math.max(1, batchSize)));
            if (target == CibleImport.PARCELLES) {
                for (int i = 0; i < batch.size(); i++) {
                    try { upsertParcelle(batch.get(i)); accepted++; }
                    catch (RuntimeException e) { rejects.add(reject(execution, start + i + 1, safeMessage(e), batch.get(i))); }
                }
                continue;
            }
            String collection = collectionFor(target);
            List<WriteModel<Document>> writes = new ArrayList<>();
            List<WriteModel<Document>> maturitySnapshots = new ArrayList<>();
            List<Integer> lineNumbers = new ArrayList<>();
            for (int i = 0; i < batch.size(); i++) {
                JsonNode row = batch.get(i); int line = start + i + 1;
                try {
                    Document doc = normalize(Document.parse(row.toString()));
                    validate(target, doc);
                    if (target == CibleImport.METEO || target == CibleImport.MATURITE) doc.put("source", manual ? "SAISIE_MANUELLE" : "CAPTEUR");
                    else if (target == CibleImport.CAPACITE) doc.put("source", manual ? "SAISIE_MANUELLE" : "SYSTEME_PRESSOIR");
                    Document key = naturalKey(target, doc);
                    Document fields = new Document(doc); fields.remove("_id");
                    Document update = new Document("$set", fields);
                    if (doc.get("_id") != null) update.append("$setOnInsert", new Document("_id", doc.get("_id")));
                    writes.add(new UpdateOneModel<>(key, update, new UpdateOptions().upsert(true)));
                    if (target == CibleImport.MATURITE) {
                        ObjectId vergerId = (ObjectId) doc.get("vergerId");
                        java.util.Date dateReleve = (java.util.Date) doc.get("dateReleve");
                        Document newerOrEmpty = new Document("$or", List.of(
                                new Document("maturite.dateReleve", new Document("$exists", false)),
                                new Document("maturite.dateReleve", new Document("$lt", dateReleve))));
                        Document snapshot = new Document("niveau", doc.get("niveau"))
                                .append("dateReleve", dateReleve).append("source", doc.get("source"));
                        maturitySnapshots.add(new UpdateOneModel<>(
                                new Document("_id", vergerId).append("$and", List.of(newerOrEmpty)),
                                new Document("$set", new Document("maturite", snapshot))));
                    }
                    lineNumbers.add(line);
                } catch (RuntimeException e) { rejects.add(reject(execution, line, safeMessage(e), row)); }
            }
            if (!writes.isEmpty()) {
                try {
                    mongo.getCollection(collection).bulkWrite(writes, new BulkWriteOptions().ordered(false));
                    accepted += writes.size();
                } catch (MongoBulkWriteException e) {
                    Set<Integer> failed = new HashSet<>();
                    for (var error : e.getWriteErrors()) {
                        failed.add(error.getIndex()); int index = error.getIndex();
                        rejects.add(reject(execution, lineNumbers.get(index), error.getMessage(), batch.get(lineNumbers.get(index) - start - 1)));
                    }
                    accepted += writes.size() - failed.size();
                } catch (RuntimeException e) {
                    for (int i = 0; i < writes.size(); i++) rejects.add(reject(execution, lineNumbers.get(i), safeMessage(e), batch.get(lineNumbers.get(i) - start - 1)));
                }
            }
            if (!maturitySnapshots.isEmpty()) {
                try { mongo.getCollection("vergers").bulkWrite(maturitySnapshots, new BulkWriteOptions().ordered(false)); }
                catch (RuntimeException ignored) { /* le relevé historisé reste disponible même si le résumé ne peut pas être actualisé */ }
            }
        }
        execution.setNbRejets(rejects.size());
        execution.setStatut(rejects.isEmpty() ? "SUCCES" : accepted == 0 ? "ECHEC" : "PARTIEL");
        mongo.save(execution);
        if (!rejects.isEmpty()) mongo.insert(rejects, RejetImport.class);
        return execution;
    }

    private void upsertParcelle(JsonNode row) {
        Document d = normalize(Document.parse(row.toString()));
        String vergerCode = requiredString(d, "vergerCode");
        String code = requiredString(d, "code");
        double superficie = requiredPositive(d, "superficie");
        int arbres = (int) requiredNonNegative(d, "nbArbres");
        String varieteCode = requiredString(d, "varieteCode");
        Document verger = mongo.getCollection("vergers").find(new Document("code", vergerCode)).first();
        if (verger == null) throw new IllegalArgumentException("Verger parent introuvable: " + vergerCode);
        Document variete = mongo.getCollection("varietes").find(new Document("code", varieteCode)).first();
        if (variete == null) throw new IllegalArgumentException("Variété introuvable: " + varieteCode);
        Document ref = new Document("_id", variete.get("_id")).append("code", variete.getString("code"))
                .append("nom", variete.getString("nom")).append("typeOlive", variete.getString("typeOlive"));
        List<Document> parcels = (List<Document>) verger.getOrDefault("parcelles", new ArrayList<Document>());
        Document parcel = new Document("code", code).append("superficie", superficie).append("nbArbres", arbres).append("variete", ref);
        boolean replaced = false;
        for (int i = 0; i < parcels.size(); i++) if (code.equals(parcels.get(i).getString("code"))) { parcels.set(i, parcel); replaced = true; break; }
        if (!replaced && parcels.size() >= 50) throw new IllegalArgumentException("Le verger contient déjà 50 parcelles");
        if (!replaced) parcels.add(parcel);
        double totalArea = parcels.stream().mapToDouble(p -> ((Number)p.get("superficie")).doubleValue()).sum();
        int totalTrees = parcels.stream().mapToInt(p -> ((Number)p.get("nbArbres")).intValue()).sum();
        mongo.getCollection("vergers").updateOne(new Document("_id", verger.get("_id")),
                new Document("$set", new Document("parcelles", parcels).append("superficie", totalArea).append("nbArbres", totalTrees)));
    }

    private void validate(CibleImport target, Document d) {
        String[] required = switch (target) {
            case VERGERS -> new String[]{"code","nom","actif","agriculteurId","localisation","parcelles","superficie","nbArbres","statut"};
            case VARIETES -> new String[]{"code","nom","typeOlive"};
            case RESSOURCES -> new String[]{"type","code","libelle","etat"};
            case PRESSOIRS -> new String[]{"code","nom","localisation","capaciteJournaliere"};
            case METEO -> new String[]{"dateMesure","position","temperature","pluviometrie","prevision"};
            case MATURITE -> new String[]{"vergerId","dateReleve","niveau"};
            case CAPACITE -> new String[]{"pressoirId","dateApplication","dateMaj","capaciteDisponible"};
            case PARCELLES -> throw new IllegalArgumentException("Utiliser le format parcelle rattaché à un verger");
        };
        for (String key : required) if (!d.containsKey(key) || d.get(key) == null) throw new IllegalArgumentException("Champ obligatoire absent: " + key);
        if (target == CibleImport.MATURITE) {
            double n = requiredNonNegative(d, "niveau"); if (n > 100) throw new IllegalArgumentException("Le niveau de maturité doit être entre 0 et 100");
            if (!d.containsKey("source")) d.put("source", "CAPTEUR");
        }
        if (target == CibleImport.CAPACITE) {
            requiredNonNegative(d, "capaciteDisponible");
            Object rawId = d.get("pressoirId");
            if (!(rawId instanceof ObjectId pressoirId)) throw new IllegalArgumentException("Identifiant de pressoir invalide");
            Document pressoir = mongo.getCollection("pressoirs").find(new Document("_id", pressoirId)).first();
            Number max = pressoir == null ? null : pressoir.get("capaciteJournaliere", Number.class);
            if (max == null) throw new IllegalArgumentException("Capacité journalière du pressoir introuvable");
            if (((Number)d.get("capaciteDisponible")).doubleValue() > max.doubleValue())
                throw new IllegalArgumentException("La capacité disponible dépasse la capacité journalière du pressoir");
        }
        if (target == CibleImport.METEO) {
            requiredNonNegative(d, "pluviometrie"); if (!d.containsKey("source")) d.put("source", "CAPTEUR");
        }
    }

    private Document naturalKey(CibleImport t, Document d) {
        if (d.get("_id") != null) return new Document("_id", d.get("_id"));
        return switch (t) {
            case VERGERS, VARIETES, RESSOURCES, PRESSOIRS -> new Document("code", d.get("code"));
            case MATURITE -> new Document("vergerId", d.get("vergerId")).append("dateReleve", d.get("dateReleve"));
            case METEO -> new Document("dateMesure", d.get("dateMesure")).append("position", d.get("position"));
            case CAPACITE -> new Document("pressoirId", d.get("pressoirId")).append("dateApplication", d.get("dateApplication"));
            case PARCELLES -> throw new IllegalArgumentException("Cible non applicable");
        };
    }

    private Document normalize(Document d) {
        for (String key : new ArrayList<>(d.keySet())) d.put(key, normalizeValue(key, d.get(key)));
        return d;
    }
    private Object normalizeValue(String key, Object value) {
        if (value instanceof Document child) return normalize(child);
        if (value instanceof List<?> list) return list.stream().map(v -> v instanceof Document child ? normalize(child) : v).toList();
        if (value instanceof String s && (key.equals("_id") || key.endsWith("Id")) && ObjectId.isValid(s)) return new ObjectId(s);
        if (value instanceof String s && isDate(key)) {
            try { return Date.from(Instant.parse(s)); }
            catch (DateTimeParseException ignored) {
                try { return Date.from(LocalDate.parse(s).atStartOfDay(ZoneOffset.UTC).toInstant()); }
                catch (DateTimeParseException ignored2) { throw new IllegalArgumentException("Date ISO invalide: " + key); }
            }
        }
        return value;
    }
    private boolean isDate(String key) { return key.startsWith("date") || key.equals("heureDebut") || key.equals("heureFin"); }
    private String collectionFor(CibleImport t) { return switch(t) {
        case VERGERS -> "vergers"; case VARIETES -> "varietes"; case RESSOURCES -> "ressources";
        case PRESSOIRS -> "pressoirs"; case METEO -> "mesures_meteo"; case MATURITE -> "releves_maturite";
        case CAPACITE -> "capacites_pressoir"; case PARCELLES -> throw new IllegalArgumentException("Cible non applicable");
    }; }
    private ParametreImport parameter(CibleImport target) {
        ParametreImport found = mongo.findOne(Query.query(Criteria.where("entiteCible").is(target)), ParametreImport.class);
        if (found != null) return found;
        ParametreImport p = new ParametreImport(); p.setEntiteCible(target); p.setPeriodicite("0 0 2 * * *"); p.setActif(false);
        p.setConfigureParId(currentUser.getCurrentUserId(tn.isims.oliveconnect.entity.Role.ADMINISTRATEUR));
        return mongo.save(p);
    }
    private ImportExecution newExecution(ParametreImport p, String file, long read, long rejects, String status) {
        ImportExecution e = new ImportExecution(); e.setParametreId(p.getId()); e.setDateExecution(Instant.now());
        e.setFichier(file); e.setNbLignesLues(read); e.setNbRejets(rejects); e.setStatut(status);
        return mongo.save(e);
    }
    private RejetImport reject(ImportExecution e, long line, String reason, JsonNode raw) {
        RejetImport r = new RejetImport(); r.setImportId(e.getId()); r.setLigne(line); r.setMotif(reason);
        r.setContenuBrut(raw.toString().substring(0, Math.min(3500, raw.toString().length()))); return r;
    }
    private void saveReject(ImportExecution e, long line, String reason, String raw) {
        RejetImport r = new RejetImport(); r.setImportId(e.getId()); r.setLigne(line); r.setMotif(reason); r.setContenuBrut(raw);
        mongo.save(r);
    }
    private Path importDirectory() { return Path.of(configuredDirectory).toAbsolutePath().normalize(); }
    private Path resolveFile(String name) {
        if (name == null || name.isBlank() || !Path.of(name).getFileName().toString().equals(name) || !name.toLowerCase(Locale.ROOT).endsWith(".json"))
            throw new BusinessValidationException("Nom de fichier JSON invalide");
        Path dir = importDirectory(); Path file = dir.resolve(name).normalize();
        try { Files.createDirectories(dir); if (!file.startsWith(dir) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new IOException(); }
        catch (IOException e) { throw new ResourceNotFoundException("Fichier absent du dossier d'import configuré"); }
        return file;
    }
    private ObjectId parseId(String s) { if (!ObjectId.isValid(s)) throw new BusinessValidationException("Identifiant invalide"); return new ObjectId(s); }
    private String safeMessage(Exception e) { return e.getMessage() == null ? "Ligne invalide" : e.getMessage().substring(0, Math.min(500, e.getMessage().length())); }
    private String requiredString(Document d, String k) { Object v=d.get(k); if (!(v instanceof String s) || s.isBlank()) throw new IllegalArgumentException("Champ invalide: " + k); return s.trim(); }
    private double requiredPositive(Document d, String k) { double n=requiredNonNegative(d,k); if (n<=0) throw new IllegalArgumentException(k+" doit être positif"); return n; }
    private double requiredNonNegative(Document d, String k) { Object v=d.get(k); if (!(v instanceof Number n) || !Double.isFinite(n.doubleValue()) || n.doubleValue()<0) throw new IllegalArgumentException(k+" doit être un nombre positif ou nul"); return n.doubleValue(); }
}
