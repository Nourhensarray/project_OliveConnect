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
import tn.isims.oliveconnect.dto.DemandeRecolteCreateRequest;
import tn.isims.oliveconnect.dto.DemandeRecolteResponse;
import tn.isims.oliveconnect.dto.DemandeRecolteUpdateRequest;
import tn.isims.oliveconnect.dto.DemandeRefusRequest;
import tn.isims.oliveconnect.dto.DemandeValidationRequest;
import tn.isims.oliveconnect.dto.VergerOptionResponse;
import tn.isims.oliveconnect.entity.StatutDemande;
import tn.isims.oliveconnect.service.DemandeRecolteService;

import java.util.List;

@RestController
@RequestMapping("/api/demandes-recolte")
@RequiredArgsConstructor
public class DemandeRecolteController {

    private final DemandeRecolteService demandeRecolteService;

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<DemandeRecolteResponse> declarerRecolte(
            @Valid @RequestBody DemandeRecolteCreateRequest request) {
        DemandeRecolteResponse response = demandeRecolteService.declarerRecolte(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/mes-demandes")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<List<DemandeRecolteResponse>> listerMesDemandes() {
        return ResponseEntity.ok(demandeRecolteService.listerMesDemandes());
    }

    @GetMapping("/mes-vergers")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<List<VergerOptionResponse>> listerMesVergersActifs() {
        return ResponseEntity.ok(demandeRecolteService.listerMesVergersActifs());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<DemandeRecolteResponse> modifierDemande(
            @PathVariable String id,
            @Valid @RequestBody DemandeRecolteUpdateRequest request) {
        return ResponseEntity.ok(demandeRecolteService.modifierDemande(id, request));
    }

    @PatchMapping("/{id}/annuler")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<DemandeRecolteResponse> annulerDemande(@PathVariable String id) {
        return ResponseEntity.ok(demandeRecolteService.annulerDemande(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<List<DemandeRecolteResponse>> listerDemandesPourResponsable(
            @RequestParam(required = false) StatutDemande statut) {
        return ResponseEntity.ok(demandeRecolteService.listerDemandesPourResponsable(statut));
    }

    @PatchMapping("/{id}/valider")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<DemandeRecolteResponse> validerDemande(
            @PathVariable String id,
            @RequestBody(required = false) DemandeValidationRequest request) {
        return ResponseEntity.ok(demandeRecolteService.validerDemande(id, request));
    }

    @PatchMapping("/{id}/refuser")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<DemandeRecolteResponse> refuserDemande(
            @PathVariable String id,
            @Valid @RequestBody DemandeRefusRequest request) {
        return ResponseEntity.ok(demandeRecolteService.refuserDemande(id, request));
    }
}
