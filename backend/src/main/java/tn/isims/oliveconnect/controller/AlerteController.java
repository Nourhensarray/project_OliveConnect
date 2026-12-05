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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.dto.AlerteCreateRequest;
import tn.isims.oliveconnect.dto.AlerteResponse;
import tn.isims.oliveconnect.dto.CollecteResponse;
import tn.isims.oliveconnect.entity.StatutAlerte;
import tn.isims.oliveconnect.service.AlerteService;

import java.util.List;

@RestController
@RequestMapping("/api/alertes")
@RequiredArgsConstructor
public class AlerteController {

    private final AlerteService alerteService;

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<AlerteResponse> signalerAlerte(@Valid @RequestBody AlerteCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(alerteService.signalerAlerte(request));
    }

    @GetMapping("/mes-alertes")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<List<AlerteResponse>> listerMesAlertes() {
        return ResponseEntity.ok(alerteService.listerMesAlertes());
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<List<AlerteResponse>> listerAlertes(
            @RequestParam(required = false) StatutAlerte statut) {
        return ResponseEntity.ok(alerteService.listerAlertes(statut));
    }

    @PatchMapping("/{id}/prendre-en-charge")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<AlerteResponse> prendreEnCharge(@PathVariable String id) {
        return ResponseEntity.ok(alerteService.prendreEnCharge(id));
    }

    @PostMapping("/{id}/collecte-urgente")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<CollecteResponse> genererCollecteUrgente(@PathVariable String id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(alerteService.genererCollecteUrgente(id));
    }

    @PatchMapping("/{id}/traiter")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<AlerteResponse> marquerTraitee(@PathVariable String id) {
        return ResponseEntity.ok(alerteService.marquerTraitee(id));
    }

    @PatchMapping("/{id}/cloturer")
    @PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<AlerteResponse> cloturer(@PathVariable String id) {
        return ResponseEntity.ok(alerteService.cloturer(id));
    }
}
