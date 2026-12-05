package tn.isims.oliveconnect.controller;

import java.time.Instant;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tn.isims.oliveconnect.dto.PerformanceDashboardResponse;
import tn.isims.oliveconnect.security.CustomUserDetails;
import tn.isims.oliveconnect.service.PerformanceService;

@RestController
@RequestMapping("/api/performances")
public class PerformanceController {

    private final PerformanceService performanceService;

    public PerformanceController(PerformanceService performanceService) {
        this.performanceService = performanceService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR', 'RESPONSABLE_COLLECTE', 'RESPONSABLE_PRESSOIR') and hasAuthority('CONSULTER_TABLEAU_BORD')")
    public PerformanceDashboardResponse getPerformances(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant dateDebut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant dateFin) {
        return performanceService.getPerformances(userDetails, dateDebut, dateFin);
    }

    @PostMapping("/recalculer")
    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public Map<String, Object> recalculerIndicateurs(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant dateDebut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant dateFin) {
        int saved = performanceService.recalculerEtSauvegarderIndicateurs(userDetails, dateDebut, dateFin);
        return Map.of("indicateursEnregistres", saved);
    }
}
