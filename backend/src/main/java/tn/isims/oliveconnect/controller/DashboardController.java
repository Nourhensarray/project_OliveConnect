package tn.isims.oliveconnect.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tn.isims.oliveconnect.dto.DashboardResponse;
import tn.isims.oliveconnect.security.CustomUserDetails;
import tn.isims.oliveconnect.service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR', 'RESPONSABLE_COLLECTE', 'RESPONSABLE_PRESSOIR') and hasAuthority('CONSULTER_TABLEAU_BORD')")
    public DashboardResponse getDashboard(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return dashboardService.getDashboard(userDetails);
    }
}
