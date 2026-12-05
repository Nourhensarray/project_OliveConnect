package tn.isims.oliveconnect.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.isims.oliveconnect.dto.CreateDroitRequest;
import tn.isims.oliveconnect.dto.DroitResponse;
import tn.isims.oliveconnect.dto.RoleConfigResponse;
import tn.isims.oliveconnect.dto.UpdateRolePermissionsRequest;
import tn.isims.oliveconnect.entity.Droit;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.RoleConfig;
import tn.isims.oliveconnect.repository.DroitRepository;
import tn.isims.oliveconnect.repository.RoleConfigRepository;
import tn.isims.oliveconnect.repository.UserRepository;

@Service
public class RoleService {

    public static final List<Droit> DEFAULT_DROITS = List.of(
            new Droit("CREER_COMPTE", "Créer des comptes utilisateurs", "Comptes & Accès"),
            new Droit("GERER_COMPTES", "Modifier, activer et désactiver des comptes", "Comptes & Accès"),
            new Droit("GERER_ROLES", "Configurer les rôles et leurs droits", "Comptes & Accès"),
            new Droit("CONSULTER_TOUS_VERGERS", "Consulter l'ensemble des vergers", "Vergers"),
            new Droit("CONSULTER_SES_VERGERS", "Consulter uniquement ses vergers autorisés", "Vergers"),
            new Droit("CONSULTER_TABLEAU_BORD", "Accéder au tableau de bord", "Tableau de bord"),
            new Droit("DEMANDER_RECOLTE", "Soumettre des demandes de récolte", "Collecte"),
            new Droit("SIGNALER_ALERTE", "Signaler des alertes terrain", "Collecte"),
            new Droit("GERER_COLLECTES", "Valider et planifier les collectes", "Collecte"),
            new Droit("GERER_TOURNEES", "Piloter les tournées et saisies terrain", "Collecte"),
            new Droit("GERER_LOGISTIQUE", "Gérer les ressources, tracteurs et bennes", "Logistique"),
            new Droit("GERER_PRESSOIR", "Gérer la capacité et les réceptions du pressoir", "Pressoir")
    );

    private static final Set<String> PROTECTED_ADMIN_DROITS = Set.of(
            "CREER_COMPTE", "GERER_COMPTES", "GERER_ROLES", "CONSULTER_TABLEAU_BORD"
    );

    private final RoleConfigRepository roleConfigRepository;
    private final DroitRepository droitRepository;
    private final UserRepository userRepository;

    public RoleService(
            RoleConfigRepository roleConfigRepository,
            DroitRepository droitRepository,
            UserRepository userRepository) {
        this.roleConfigRepository = roleConfigRepository;
        this.droitRepository = droitRepository;
        this.userRepository = userRepository;
    }

    public List<DroitResponse> getAllDroits() {
        return droitRepository.findAll()
                .stream()
                .map(d -> new DroitResponse(d.getCode(), d.getDescription(), d.getCategorie()))
                .toList();
    }

    public DroitResponse createDroit(CreateDroitRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (droitRepository.existsById(code)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Ce code de droit existe déjà : " + code);
        }

        Droit saved = droitRepository.save(new Droit(
                code,
                request.description().trim(),
                request.categorie().trim()
        ));
        return new DroitResponse(saved.getCode(), saved.getDescription(), saved.getCategorie());
    }

    public List<RoleConfigResponse> getAllRoles() {
        return roleConfigRepository.findAll()
                .stream()
                .map(config -> {
                    long userCount = 0L;
                    try {
                        userCount = userRepository.countByRole(Role.valueOf(config.getNom()));
                    } catch (IllegalArgumentException ignored) {
                        userCount = 0L;
                    }
                    List<String> droits = config.getDroits();
                    try {
                        if (!Role.valueOf(config.getNom()).canAccessDashboard()) {
                            droits = droits.stream()
                                    .filter(droit -> !"CONSULTER_TABLEAU_BORD".equals(droit))
                                    .toList();
                        }
                    } catch (IllegalArgumentException ignored) {
                        // Un rôle inconnu ne reçoit pas de droits fonctionnels spécifiques.
                    }
                    return new RoleConfigResponse(
                            config.getNom(),
                            config.getLibelle(),
                            droits,
                            userCount
                    );
                })
                .toList();
    }

    public RoleConfigResponse updateRole(String roleName, UpdateRolePermissionsRequest request) {
        RoleConfig config = roleConfigRepository.findById(roleName)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Rôle introuvable en base : " + roleName));

        Set<String> validCodes = droitRepository.findAll().stream()
                .map(Droit::getCode)
                .collect(Collectors.toSet());

        Set<String> sanitizedDroits = new LinkedHashSet<>();
        for (String code : request.droits()) {
            if (!validCodes.contains(code)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Droit introuvable en base : " + code);
            }
            sanitizedDroits.add(code);
        }

        try {
            if (!Role.valueOf(roleName).canAccessDashboard()) {
                sanitizedDroits.remove("CONSULTER_TABLEAU_BORD");
            }
        } catch (IllegalArgumentException ignored) {
            // Le contrôleur ne propose que les rôles connus.
        }

        if (Role.ADMINISTRATEUR.name().equals(roleName)) {
            sanitizedDroits.addAll(PROTECTED_ADMIN_DROITS);
        }

        config.setLibelle(request.libelle().trim());
        config.setDroits(new ArrayList<>(sanitizedDroits));
        RoleConfig saved = roleConfigRepository.save(config);

        long userCount = 0L;
        try {
            userCount = userRepository.countByRole(Role.valueOf(saved.getNom()));
        } catch (IllegalArgumentException ignored) {
            userCount = 0L;
        }
        return new RoleConfigResponse(saved.getNom(), saved.getLibelle(), saved.getDroits(), userCount);
    }
}
