package tn.isims.oliveconnect.dto;

import java.util.List;
import java.util.Map;

public record DashboardResponse(
        String role,
        String roleLibelle,
        List<String> droits,
        long totalUtilisateurs,
        long utilisateursActifs,
        long totalVergersAccessibles,
        long totalRoles,
        Map<String, Long> repartitionParRole,
        List<String> modulesAccessibles
) {}
