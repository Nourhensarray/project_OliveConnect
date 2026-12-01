package tn.isims.oliveconnect.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.dto.AffectationRequest;
import tn.isims.oliveconnect.dto.ChefEquipeOptionResponse;
import tn.isims.oliveconnect.dto.TourneeCreateRequest;
import tn.isims.oliveconnect.dto.TourneeResponse;
import tn.isims.oliveconnect.entity.StatutTournee;
import tn.isims.oliveconnect.service.TourneeService;

import java.util.List;

@RestController
@RequestMapping("/api/tournees")
@RequiredArgsConstructor
public class TourneeController {

    private final TourneeService tourneeService;

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<TourneeResponse> planifierTournee(@Valid @RequestBody TourneeCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tourneeService.planifierTournee(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE', 'ROLE_RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<List<TourneeResponse>> listerTournees(
            @RequestParam(required = false) StatutTournee statut) {
        return ResponseEntity.ok(tourneeService.listerTournees(statut));
    }

    @PostMapping("/{id}/affectations")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE', 'ROLE_RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<TourneeResponse> ajouterAffectation(
            @PathVariable String id,
            @Valid @RequestBody AffectationRequest request) {
        return ResponseEntity.ok(tourneeService.ajouterAffectation(id, request));
    }

    @DeleteMapping("/{id}/affectations/{affectationId}")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE', 'ROLE_RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<TourneeResponse> retirerAffectation(
            @PathVariable String id,
            @PathVariable String affectationId) {
        return ResponseEntity.ok(tourneeService.retirerAffectation(id, affectationId));
    }

    @GetMapping("/mes-tournees")
    @PreAuthorize("hasAnyAuthority('ROLE_CHEF_EQUIPE', 'CHEF_EQUIPE')")
    public ResponseEntity<List<TourneeResponse>> listerMesTournees(
            @RequestParam(required = false) Boolean aujourdhui) {
        return ResponseEntity.ok(tourneeService.listerMesTournees(aujourdhui));
    }

    @GetMapping("/chefs-equipe")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<List<ChefEquipeOptionResponse>> listerChefsEquipe() {
        return ResponseEntity.ok(tourneeService.listerChefsEquipe());
    }

    @PatchMapping("/{id}/annuler")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<TourneeResponse> annulerTournee(@PathVariable String id) {
        return ResponseEntity.ok(tourneeService.annulerTournee(id));
    }

    @PatchMapping("/{id}/demarrer")
    @PreAuthorize("hasAnyAuthority('ROLE_CHEF_EQUIPE', 'CHEF_EQUIPE')")
    public ResponseEntity<TourneeResponse> demarrerTournee(@PathVariable String id) {
        return ResponseEntity.ok(tourneeService.demarrerTournee(id));
    }

    @PatchMapping("/{id}/terminer")
    @PreAuthorize("hasAnyAuthority('ROLE_CHEF_EQUIPE', 'CHEF_EQUIPE')")
    public ResponseEntity<TourneeResponse> terminerTournee(@PathVariable String id) {
        return ResponseEntity.ok(tourneeService.terminerTournee(id));
    }
}
