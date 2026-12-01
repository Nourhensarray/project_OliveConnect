package tn.isims.oliveconnect.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

import tn.isims.oliveconnect.dto.DashboardResponse;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.RoleConfig;
import tn.isims.oliveconnect.entity.User;
import tn.isims.oliveconnect.repository.RoleConfigRepository;
import tn.isims.oliveconnect.repository.UserRepository;
import tn.isims.oliveconnect.repository.VergerRepository;
import tn.isims.oliveconnect.security.CustomUserDetails;

@Service
public class DashboardService {

    private final UserRepository userRepository;
    private final RoleConfigRepository roleConfigRepository;
    private final VergerRepository vergerRepository;

    public DashboardService(
            UserRepository userRepository,
            RoleConfigRepository roleConfigRepository,
            VergerRepository vergerRepository) {
        this.userRepository = userRepository;
        this.roleConfigRepository = roleConfigRepository;
        this.vergerRepository = vergerRepository;
    }

    public DashboardResponse getDashboard(CustomUserDetails userDetails) {
        User user = userDetails.getUser();
        List<String> droits = userDetails.getDroits();

        List<RoleConfig> allRoles = roleConfigRepository.findAll();
        String roleLibelle = allRoles.stream()
                .filter(rc -> rc.getNom().equals(user.getRole().name()))
                .map(RoleConfig::getLibelle)
                .findFirst()
                .orElseGet(() -> user.getRole().getLibelle());

        boolean isAdmin = user.getRole() == Role.ADMINISTRATEUR;
        long totalUsers = isAdmin ? userRepository.count() : 0L;
        long activeUsers = isAdmin ? userRepository.countByActif(true) : 0L;
        long totalRoles = isAdmin ? allRoles.size() : 0L;

        long vergersCount = 0L;
        if (droits.contains("CONSULTER_TOUS_VERGERS")) {
            vergersCount = vergerRepository.count();
        } else if (droits.contains("CONSULTER_SES_VERGERS")) {
            vergersCount = ObjectId.isValid(user.getId())
                    ? vergerRepository.findByAgriculteurId(new ObjectId(user.getId())).size()
                    : 0L;
        }

        Map<String, Long> repartition = new LinkedHashMap<>();
        if (isAdmin) {
            for (RoleConfig rc : allRoles) {
                try {
                    Role r = Role.valueOf(rc.getNom());
                    repartition.put(rc.getLibelle(), userRepository.countByRole(r));
                } catch (IllegalArgumentException ignored) {
                    repartition.put(rc.getLibelle(), 0L);
                }
            }
        }

        List<String> modules = resolveAccessibleModules(user.getRole(), droits);

        return new DashboardResponse(
                user.getRole().name(),
                roleLibelle,
                droits,
                totalUsers,
                activeUsers,
                vergersCount,
                totalRoles,
                repartition,
                modules
        );
    }

    private List<String> resolveAccessibleModules(Role role, List<String> droits) {
        List<String> modules = new ArrayList<>();
        if (droits.contains("CONSULTER_TABLEAU_BORD")) {
            modules.add("Tableau de bord");
        }
        if (droits.contains("CONSULTER_TOUS_VERGERS")) {
            modules.add("Tous les vergers");
        } else if (droits.contains("CONSULTER_SES_VERGERS")) {
            modules.add("Mes vergers autorisés");
        }
        if (role == Role.ADMINISTRATEUR && (droits.contains("GERER_COMPTES") || droits.contains("CREER_COMPTE"))) {
            modules.add("Gestion des comptes");
        }
        if (role == Role.ADMINISTRATEUR && droits.contains("GERER_ROLES")) {
            modules.add("Gestion des rôles & droits");
        }
        if (droits.contains("GERER_COLLECTES") || droits.contains("DEMANDER_RECOLTE")) {
            modules.add("Collecte & demandes");
        }
        if (droits.contains("GERER_TOURNEES")) {
            modules.add("Pilotage des tournées");
        }
        if (droits.contains("GERER_LOGISTIQUE")) {
            modules.add("Logistique & ressources");
        }
        if (droits.contains("GERER_PRESSOIR")) {
            modules.add("Pressoir & réceptions");
        }
        return modules;
    }
}
