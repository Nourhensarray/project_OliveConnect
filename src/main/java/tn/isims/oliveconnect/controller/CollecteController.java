package tn.isims.oliveconnect.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.dto.CollecteResponse;
import tn.isims.oliveconnect.dto.CollecteUpdateRequest;
import tn.isims.oliveconnect.dto.SaisieRequest;
import tn.isims.oliveconnect.entity.StatutCollecte;
import tn.isims.oliveconnect.service.CollecteService;

import java.util.List;

@RestController
@RequestMapping("/api/collectes")
@RequiredArgsConstructor
public class CollecteController {

    private final CollecteService collecteService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<List<CollecteResponse>> listerCollectes(
            @RequestParam(required = false) StatutCollecte statut) {
        return ResponseEntity.ok(collecteService.listerCollectes(statut));
    }

    @GetMapping("/mes-collectes")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<List<CollecteResponse>> listerMesCollectes() {
        return ResponseEntity.ok(collecteService.listerMesCollectes());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<CollecteResponse> modifierCollecte(
            @PathVariable String id,
            @Valid @RequestBody CollecteUpdateRequest request) {
        return ResponseEntity.ok(collecteService.modifierCollecte(id, request));
    }

    @PatchMapping("/{id}/annuler")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<CollecteResponse> annulerCollecte(@PathVariable String id) {
        return ResponseEntity.ok(collecteService.annulerCollecte(id));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<CollecteResponse> consulterCollecte(@PathVariable String id) {
        return ResponseEntity.ok(collecteService.consulterCollecte(id));
    }

    @PostMapping("/{id}/saisies")
    @PreAuthorize("hasAnyAuthority('ROLE_CHEF_EQUIPE', 'CHEF_EQUIPE')")
    public ResponseEntity<CollecteResponse> ajouterSaisie(
            @PathVariable String id,
            @Valid @RequestBody SaisieRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(collecteService.ajouterSaisie(id, request));
    }
}
