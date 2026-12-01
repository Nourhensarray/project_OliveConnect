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
import tn.isims.oliveconnect.dto.CalendrierSlotResponse;
import tn.isims.oliveconnect.dto.DisponibiliteRessourceResponse;
import tn.isims.oliveconnect.dto.RessourceResponse;
import tn.isims.oliveconnect.dto.RessourceSaveRequest;
import tn.isims.oliveconnect.entity.EtatRessource;
import tn.isims.oliveconnect.entity.TypeRessource;
import tn.isims.oliveconnect.service.RessourceService;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/ressources")
@RequiredArgsConstructor
public class RessourceController {

    private final RessourceService ressourceService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE', 'ROLE_RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<List<RessourceResponse>> listerRessources(
            @RequestParam(required = false) EtatRessource etat,
            @RequestParam(required = false) TypeRessource type) {
        return ResponseEntity.ok(ressourceService.listerRessources(etat, type));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<RessourceResponse> creerRessource(@Valid @RequestBody RessourceSaveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ressourceService.creerRessource(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<RessourceResponse> modifierRessource(
            @PathVariable String id,
            @Valid @RequestBody RessourceSaveRequest request) {
        return ResponseEntity.ok(ressourceService.modifierRessource(id, request));
    }

    @PatchMapping("/{id}/annuler")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<RessourceResponse> annulerRessource(@PathVariable String id) {
        return ResponseEntity.ok(ressourceService.annulerRessource(id));
    }

    @GetMapping("/{id}/calendrier")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE', 'ROLE_RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<List<CalendrierSlotResponse>> consulterCalendrier(
            @PathVariable String id,
            @RequestParam(required = false) Instant debut,
            @RequestParam(required = false) Instant fin) {
        return ResponseEntity.ok(ressourceService.consulterCalendrier(id, debut, fin));
    }

    @GetMapping("/{id}/disponibilite")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE', 'ROLE_RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<DisponibiliteRessourceResponse> verifierDisponibilite(
            @PathVariable String id,
            @RequestParam Instant debut,
            @RequestParam Instant fin,
            @RequestParam(required = false) Integer quantite) {
        return ResponseEntity.ok(ressourceService.verifierDisponibilite(id, debut, fin, quantite, null));
    }
}
