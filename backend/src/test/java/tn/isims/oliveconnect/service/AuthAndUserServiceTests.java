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

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private UserService userService;
    private AuthService authService;
    private RoleService roleService;
    private VergerService vergerService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService("oliveconnect-test-secret-key-minimum-32-characters-long", 3600000);
        CustomUserDetailsService userDetailsService =
                new CustomUserDetailsService(userRepository, roleConfigRepository);
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        AuthenticationManager authenticationManager = new ProviderManager(provider);

        userService = new UserService(userRepository, roleConfigRepository, passwordEncoder);
        authService = new AuthService(
                authenticationManager, userRepository, roleConfigRepository, passwordEncoder, jwtService);
        roleService = new RoleService(roleConfigRepository, droitRepository, userRepository);
        vergerService = new VergerService(vergerRepository, userRepository);
    }

    @Test
    void createAgriculteurGeneratesAdhesionAndHashesPassword() {
        RegisterRequest req = new RegisterRequest(
                "Trabelsi", "Karim", "Karim@OliveConnect.tn",
                "Secret123!", "+21622000111", Role.AGRICULTEUR, null, "Sfax");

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
                "Secret123!", null, Role.CHEF_EQUIPE, null, null);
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
    void createDroitPersistsToDatabase() {
        when(droitRepository.existsById("EXPORTER_RAPPORTS")).thenReturn(false);
        when(droitRepository.save(any(Droit.class))).thenAnswer(inv -> inv.getArgument(0));

        DroitResponse created = roleService.createDroit(new CreateDroitRequest(
                "exporter_rapports", "Exporter les rapports PDF", "Tableau de bord"));

        assertEquals("EXPORTER_RAPPORTS", created.code());
        verify(droitRepository).save(any(Droit.class));
    }

    @Test
    void agriculteurOnlySeesAuthorizedVergersAndCanCreateOwnVerger() {
        User farmer = new User("Trabelsi", "Karim", "farmer@oliveconnect.tn", "hash", Role.AGRICULTEUR);
        farmer.setId("65b000000000000000000001");
        farmer.setActif(true);

        User admin = new User("Admin", "Boss", "admin@oliveconnect.tn", "hash", Role.ADMINISTRATEUR);
        admin.setId("65b000000000000000000002");
        admin.setActif(true);

        VergerStatut statut = new VergerStatut("MATURE", "INITIAL", "2026-2027", Instant.now());
        GeoPoint point = new GeoPoint(10.76, 34.74);

        Verger v1 = new Verger("V1", "Verger 1", true, farmer.getId(), "Sfax", 10.0, 200, "Chemlali", statut, point, List.of());
        Verger v2 = new Verger("V2", "Verger 2", true, "65b000000000000000000099", "Sousse", 5.0, 100, "Chetoui", statut, point, List.of());

        when(userRepository.findAll()).thenReturn(List.of(farmer, admin));
        when(vergerRepository.findByAgriculteurId(farmer.getId())).thenReturn(List.of(v1));
        when(vergerRepository.findAll()).thenReturn(List.of(v1, v2));

        List<VergerResponse> farmerVergers = vergerService.getAccessibleVergers(
                new CustomUserDetails(farmer, List.of("CONSULTER_SES_VERGERS")));
        assertEquals(1, farmerVergers.size());
        assertEquals("V1", farmerVergers.get(0).code());

        List<VergerResponse> adminVergers = vergerService.getAccessibleVergers(
                new CustomUserDetails(admin, List.of("CONSULTER_TOUS_VERGERS")));
        assertEquals(2, adminVergers.size());

        when(vergerRepository.existsByCode("V3")).thenReturn(false);
        when(vergerRepository.save(any(Verger.class))).thenAnswer(inv -> {
            Verger v = inv.getArgument(0);
            v.setId("v3-id");
            return v;
        });

        VergerResponse created = vergerService.createVerger(
                new CreateVergerRequest("v3", "Verger 3", null, "Sfax", 6.5, 180, "Chemlali", "MATURE", null, null),
                new CustomUserDetails(farmer, List.of("CONSULTER_SES_VERGERS")));
        assertEquals("V3", created.code());
        assertEquals(farmer.getId(), created.agriculteurId());
    }
}
