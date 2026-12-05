package tn.isims.oliveconnect.controller;

import tools.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.isims.oliveconnect.dto.ImportConfigurationRequest;
import tn.isims.oliveconnect.dto.ImportLancerRequest;
import tn.isims.oliveconnect.entity.CibleImport;
import tn.isims.oliveconnect.entity.ImportExecution;
import tn.isims.oliveconnect.entity.ParametreImport;
import tn.isims.oliveconnect.entity.RejetImport;
import tn.isims.oliveconnect.service.ImportService;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/imports")
@RequiredArgsConstructor
public class ImportController {
    private final ImportService importService;
    private final MongoTemplate mongo;

    @GetMapping("/fichiers")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMINISTRATEUR', 'ADMINISTRATEUR')")
    public List<String> fichiersDisponibles() { return importService.listFiles(); }

    @GetMapping("/historique")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMINISTRATEUR', 'ADMINISTRATEUR')")
    public List<ImportExecution> historique() { return importService.history(); }

    @GetMapping("/{id}/rejets")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMINISTRATEUR', 'ADMINISTRATEUR')")
    public List<RejetImport> rejets(@PathVariable String id) { return importService.rejects(id); }

    @PostMapping("/lancer")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMINISTRATEUR', 'ADMINISTRATEUR')")
    public ResponseEntity<ImportExecution> lancer(@Valid @RequestBody ImportLancerRequest request) {
        return ResponseEntity.ok(importService.run(request.cible(), request.fichier()));
    }

    @PutMapping("/parametres")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMINISTRATEUR', 'ADMINISTRATEUR')")
    public ParametreImport configurer(@Valid @RequestBody ImportConfigurationRequest request) {
        return importService.configure(request.cible(), request.fichier(), request.periodicite(), request.actif());
    }

    @PostMapping("/saisie/{cible}")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMINISTRATEUR', 'ADMINISTRATEUR')")
    public ResponseEntity<ImportExecution> saisir(@PathVariable CibleImport cible, @RequestBody JsonNode ligne) {
        return ResponseEntity.ok(importService.manual(cible, ligne));
    }

    @PostMapping("/saisie-logistique/{cible}")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<ImportExecution> saisirLogistique(@PathVariable CibleImport cible, @RequestBody JsonNode ligne) {
        return ResponseEntity.ok(importService.manualLogistique(cible, ligne));
    }

    @GetMapping("/saisie/references")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMINISTRATEUR', 'ADMINISTRATEUR')")
    public Map<String, List<Map<String, String>>> referencesSaisie() {
        List<Map<String, String>> vergers = mongo.find(Query.query(org.springframework.data.mongodb.core.query.Criteria.where("actif").is(true)), Document.class, "vergers")
                .stream().map(d -> Map.of("id", id(d.get("_id")), "code", d.getString("code"), "nom", d.getString("nom"))).toList();
        List<Map<String, String>> pressoirs = mongo.findAll(Document.class, "pressoirs")
                .stream().map(d -> Map.of("id", id(d.get("_id")), "code", d.getString("code"), "nom", d.getString("nom"))).toList();
        return Map.of("vergers", vergers, "pressoirs", pressoirs);
    }

    @GetMapping("/saisie-logistique/references")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_LOGISTIQUE')")
    public Map<String, List<Map<String, String>>> referencesSaisieLogistique() {
        List<Map<String, String>> vergers = mongo.find(Query.query(org.springframework.data.mongodb.core.query.Criteria.where("actif").is(true)), Document.class, "vergers")
                .stream().map(d -> Map.of("id", id(d.get("_id")), "code", d.getString("code"), "nom", d.getString("nom"))).toList();
        return Map.of("vergers", vergers, "pressoirs", List.of());
    }

    @GetMapping("/references")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMINISTRATEUR', 'ADMINISTRATEUR')")
    public Map<String, List<Map<String, String>>> references() {
        List<Map<String, String>> vergers = mongo.find(Query.query(org.springframework.data.mongodb.core.query.Criteria.where("actif").is(true)), Document.class, "vergers")
                .stream().map(d -> Map.of("id", id(d.get("_id")), "code", d.getString("code"), "nom", d.getString("nom"))).toList();
        List<Map<String, String>> pressoirs = mongo.findAll(Document.class, "pressoirs")
                .stream().map(d -> Map.of("id", id(d.get("_id")), "code", d.getString("code"), "nom", d.getString("nom"))).toList();
        return Map.of("vergers", vergers, "pressoirs", pressoirs);
    }

    @GetMapping("/cibles")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMINISTRATEUR', 'ADMINISTRATEUR')")
    public List<CibleImport> cibles() { return List.of(CibleImport.values()); }

    private String id(Object value) { return value instanceof ObjectId oid ? oid.toHexString() : String.valueOf(value); }
}
