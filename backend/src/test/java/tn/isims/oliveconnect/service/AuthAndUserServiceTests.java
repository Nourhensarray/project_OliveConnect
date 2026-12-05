package tn.isims.oliveconnect.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import tn.isims.oliveconnect.dto.AuthResponse;
import tn.isims.oliveconnect.dto.CreateDroitRequest;
import tn.isims.oliveconnect.dto.CreateVergerRequest;
import tn.isims.oliveconnect.dto.DroitResponse;
import tn.isims.oliveconnect.dto.LoginRequest;
import tn.isims.oliveconnect.dto.UpdateOwnProfileRequest;
import tn.isims.oliveconnect.dto.RegisterRequest;
import tn.isims.oliveconnect.dto.RoleConfigResponse;
import tn.isims.oliveconnect.dto.UpdateRolePermissionsRequest;
import tn.isims.oliveconnect.dto.UserResponse;
import tn.isims.oliveconnect.dto.VergerResponse;
import tn.isims.oliveconnect.entity.Droit;
import tn.isims.oliveconnect.entity.GeoPoint;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.RoleConfig;
import tn.isims.oliveconnect.entity.User;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.entity.VergerStatut;
import tn.isims.oliveconnect.repository.DroitRepository;
import tn.isims.oliveconnect.repository.RoleConfigRepository;
import tn.isims.oliveconnect.repository.PressoirRepository;
import tn.isims.oliveconnect.repository.UserRepository;
import tn.isims.oliveconnect.repository.VergerRepository;
import tn.isims.oliveconnect.security.CustomUserDetails;
import tn.isims.oliveconnect.security.CustomUserDetailsService;
import tn.isims.oliveconnect.security.JwtService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthAndUserServiceTests {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleConfigRepository roleConfigRepository;
    @Mock
    private DroitRepository droitRepository;
    @Mock
    private VergerRepository vergerRepository;
    @Mock
    private PressoirRepository pressoirRepository;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private UserService userService;
    private AuthService authService;
    private RoleService roleService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService("oliveconnect-test-secret-key-minimum-32-characters-long", 3600000);
        CustomUserDetailsService userDetailsService =
                new CustomUserDetailsService(userRepository, roleConfigRepository);
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        AuthenticationManager authenticationManager = new ProviderManager(provider);

        userService = new UserService(userRepository, roleConfigRepository, passwordEncoder, pressoirRepository);
        authService = new AuthService(
                authenticationManager, userRepository, roleConfigRepository, passwordEncoder, jwtService);
        roleService = new RoleService(roleConfigRepository, droitRepository, userRepository);
    }

    @Test
    void createAgriculteurGeneratesAdhesionAndHashesPassword() {
        RegisterRequest req = new RegisterRequest(
                "Trabelsi", "Karim", "Karim@OliveConnect.tn",
                "Secret123!", "+21622000111", Role.AGRICULTEUR, null, "Sfax", null);

        when(userRepository.existsByEmail("karim@oliveconnect.tn")).thenReturn(false);
        when(userRepository.existsByAdhesionNumeroAdherent(any())).thenReturn(false);
        when(roleConfigRepository.findById("AGRICULTEUR"))
                .thenReturn(Optional.of(new RoleConfig("AGRICULTEUR", "Agriculteur", Role.AGRICULTEUR.getDefaultDroits())));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId("u1");
            return u;
        });

        UserResponse res = userService.create(req);

        assertEquals("karim@oliveconnect.tn", res.email());
        assertEquals(Role.AGRICULTEUR, res.role());
        assertTrue(res.actif());
        assertNotNull(res.adhesion());
        assertNotNull(res.adhesion().numeroAdherent());
        assertEquals("Sfax", res.adhesion().adresse());
    }

    @Test
    void createRejectsDuplicateEmail() {
        RegisterRequest req = new RegisterRequest(
                "Ali", "Sami", "ali@oliveconnect.tn",
                "Secret123!", null, Role.CHEF_EQUIPE, null, null, null);
        when(userRepository.existsByEmail("ali@oliveconnect.tn")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> userService.create(req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void loginRejectsDeactivatedAccountAndAcceptsActiveAccount() {
        User user = new User("Admin", "One", "admin@oliveconnect.tn",
                passwordEncoder.encode("Admin123!"), Role.ADMINISTRATEUR);
        user.setId("u-admin");
        user.setDateCreation(Instant.now());
        user.setActif(false);

        when(userRepository.findByEmail("admin@oliveconnect.tn")).thenReturn(Optional.of(user));

        ResponseStatusException forbidden = assertThrows(ResponseStatusException.class,
                () -> authService.login(new LoginRequest("admin@oliveconnect.tn", "Admin123!")));
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatusCode());

        user.setActif(true);
        when(roleConfigRepository.findById("ADMINISTRATEUR"))
                .thenReturn(Optional.of(new RoleConfig("ADMINISTRATEUR", "Administrateur", Role.ADMINISTRATEUR.getDefaultDroits())));

        AuthResponse auth = authService.login(new LoginRequest("admin@oliveconnect.tn", "Admin123!"));
        assertNotNull(auth.token());
        assertTrue(jwtService.isTokenValid(auth.token()));
        assertEquals(Role.ADMINISTRATEUR, auth.user().role());
        assertTrue(auth.droits().contains("CREER_COMPTE"));
    }

    @Test
    void deactivatePreventsSelfDeactivation() {
        User admin = new User("Admin", "One", "admin@oliveconnect.tn", "hash", Role.ADMINISTRATEUR);
        admin.setId("u-admin");
        when(userRepository.findById("u-admin")).thenReturn(Optional.of(admin));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userService.deactivate("u-admin", "admin@oliveconnect.tn"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void updateOwnProfileChangesOnlyPersonalFieldsAndKeepsRole() {
        User user = new User("Trabelsi", "Karim", "karim@oliveconnect.tn", "hash", Role.AGRICULTEUR);
        user.setId("u-profile");
        when(userRepository.findById("u-profile")).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("karim@oliveconnect.tn", "u-profile")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roleConfigRepository.findById("AGRICULTEUR")).thenReturn(Optional.empty());
        CustomUserDetails details = new CustomUserDetails(user, Role.AGRICULTEUR.getDefaultDroits());

        UserResponse response = authService.updateProfile(details,
                new UpdateOwnProfileRequest("Nouveau", "Karim", "Karim@OliveConnect.tn", "+216 22"));

        assertEquals("karim@oliveconnect.tn", response.email());
        assertEquals("Nouveau", response.nom());
        assertEquals(Role.AGRICULTEUR, response.role());
    }

    @Test
    void updateOwnProfileRefusesEmailDejaUtilise() {
        User user = new User("Trabelsi", "Karim", "karim@oliveconnect.tn", "hash", Role.AGRICULTEUR);
        user.setId("u-profile");
        when(userRepository.findById("u-profile")).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("other@oliveconnect.tn", "u-profile")).thenReturn(true);
        CustomUserDetails details = new CustomUserDetails(user, Role.AGRICULTEUR.getDefaultDroits());
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> authService.updateProfile(
                details, new UpdateOwnProfileRequest("Karim", "Karim", "other@oliveconnect.tn", null)));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateRoleValidatesDroitsFromDatabaseAndKeepsProtectedAdminDroits() {
        when(roleConfigRepository.findById("ADMINISTRATEUR"))
                .thenReturn(Optional.of(new RoleConfig("ADMINISTRATEUR", "Administrateur", Role.ADMINISTRATEUR.getDefaultDroits())));
        when(droitRepository.findAll()).thenReturn(RoleService.DEFAULT_DROITS);
        when(roleConfigRepository.save(any(RoleConfig.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.countByRole(Role.ADMINISTRATEUR)).thenReturn(1L);

        RoleConfigResponse updated = roleService.updateRole(
                "ADMINISTRATEUR",
                new UpdateRolePermissionsRequest("Administrateur", List.of("CONSULTER_TOUS_VERGERS")));

        assertTrue(updated.droits().contains("CREER_COMPTE"));
        assertTrue(updated.droits().contains("GERER_COMPTES"));
        assertTrue(updated.droits().contains("GERER_ROLES"));
        assertTrue(updated.droits().contains("CONSULTER_TOUS_VERGERS"));
    }

    @Test
    void tableauDeBordNePeutPasEtreAttribueAuxRolesQuiNenOntPasLePerimetre() {
        when(roleConfigRepository.findById("AGRICULTEUR"))
                .thenReturn(Optional.of(new RoleConfig("AGRICULTEUR", "Agriculteur", Role.AGRICULTEUR.getDefaultDroits())));
        when(droitRepository.findAll()).thenReturn(RoleService.DEFAULT_DROITS);
        when(roleConfigRepository.save(any(RoleConfig.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.countByRole(Role.AGRICULTEUR)).thenReturn(1L);
        RoleConfigResponse response = roleService.updateRole("AGRICULTEUR",
                new UpdateRolePermissionsRequest("Agriculteur", List.of("CONSULTER_TABLEAU_BORD", "SIGNALER_ALERTE")));
        assertFalse(response.droits().contains("CONSULTER_TABLEAU_BORD"));
        assertTrue(response.droits().contains("SIGNALER_ALERTE"));
    }

    @Test
    void createDroitPersistsToDatabase() {
        when(droitRepository.existsById("EXPORTER_RAPPORTS")).thenReturn(false);
        when(droitRepository.save(any(Droit.class))).thenAnswer(inv -> inv.getArgument(0));

        DroitResponse created = roleService.createDroit(new CreateDroitRequest(
                "exporter_rapports", "Exporter les rapports PDF", "Tableau de bord"));

        assertEquals("EXPORTER_RAPPORTS", created.code());
        verify(droitRepository).save(any(Droit.class));
    }

}
