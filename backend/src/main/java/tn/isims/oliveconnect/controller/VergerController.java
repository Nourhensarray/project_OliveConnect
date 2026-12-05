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
import org.springframework.web.server.ResponseStatusException;
import tn.isims.oliveconnect.dto.VergerResponse;
import tn.isims.oliveconnect.dto.VergerSaveRequest;
import tn.isims.oliveconnect.dto.CarteEnvironsResponse;
import tn.isims.oliveconnect.dto.VergerCarteResponse;
import tn.isims.oliveconnect.dto.VergerCartePubliqueResponse;
import tn.isims.oliveconnect.dto.LocalisationDto;
import tn.isims.oliveconnect.service.VergerService;

import java.util.List;

@RestController
@RequestMapping("/api/vergers")
@RequiredArgsConstructor
public class VergerController {

    private final VergerService vergerService;

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<VergerResponse> creerVerger(@Valid @RequestBody VergerSaveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vergerService.creerVerger(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<VergerResponse> modifierVerger(
            @PathVariable String id,
            @Valid @RequestBody VergerSaveRequest request) {
        return ResponseEntity.ok(vergerService.modifierVerger(id, request));
    }

    @PatchMapping("/{id}/annuler")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<VergerResponse> annulerVerger(@PathVariable String id) {
        return ResponseEntity.ok(vergerService.annulerVerger(id));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<VergerResponse> consulterVerger(@PathVariable String id) {
        return ResponseEntity.ok(vergerService.consulterVerger(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR')")
    public ResponseEntity<List<VergerResponse>> listerMesVergers(
            @RequestParam(required = false) Boolean actif) {
        return ResponseEntity.ok(vergerService.listerMesVergers(actif));
    }

    @GetMapping("/carte")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR', 'ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<List<VergerCarteResponse>> listerVergersPourCarte(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "500") int size) {
        if (page < 0 || size < 1 || size > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page invalide (taille autorisée : 1 à 500)");
        }
        return ResponseEntity.ok(vergerService.listerVergersPourCarte(page, size));
    }

    @GetMapping("/carte/publique")
    public ResponseEntity<List<VergerCartePubliqueResponse>> cartePublique(
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) String variete) {
        return ResponseEntity.ok(vergerService.listerPositionsCartePublique(statut, variete));
    }

    @GetMapping("/carte/environs")
    @PreAuthorize("hasAnyAuthority('ROLE_AGRICULTEUR', 'AGRICULTEUR', 'ROLE_RESPONSABLE_COLLECTE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<CarteEnvironsResponse> carteEnvirons(
            @RequestParam double latitude, @RequestParam double longitude,
            @RequestParam(defaultValue = "10") double rayonKm) {
        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90
                || !Double.isFinite(longitude) || longitude < -180 || longitude > 180
                || !Double.isFinite(rayonKm) || rayonKm <= 0 || rayonKm > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coordonnees invalides ou rayon hors limites (0-100 km)");
        }
        return ResponseEntity.ok(vergerService.listerEnvirons(latitude, longitude, rayonKm));
    }
}
