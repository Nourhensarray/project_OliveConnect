package tn.isims.oliveconnect.security;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import tn.isims.oliveconnect.dto.PerformanceDashboardResponse;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.RoleConfig;
import tn.isims.oliveconnect.entity.SourceStatutVerger;
import tn.isims.oliveconnect.entity.StatutVerger;
import tn.isims.oliveconnect.entity.StatutVergerInfo;
import tn.isims.oliveconnect.entity.User;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.repository.CollecteRepository;
import tn.isims.oliveconnect.repository.DroitRepository;
import tn.isims.oliveconnect.repository.IndicateurRepository;
import tn.isims.oliveconnect.repository.ReceptionPressoirRepository;
import tn.isims.oliveconnect.repository.RoleConfigRepository;
import tn.isims.oliveconnect.repository.UserRepository;
import tn.isims.oliveconnect.repository.VergerRepository;
import tn.isims.oliveconnect.repository.AlerteRepository;
import tn.isims.oliveconnect.repository.DemandeRecolteRepository;
import tn.isims.oliveconnect.repository.PressoirRepository;
import tn.isims.oliveconnect.repository.RessourceRepository;
import tn.isims.oliveconnect.repository.TourneeRepository;
import tn.isims.oliveconnect.repository.VarieteRepository;
import tn.isims.oliveconnect.repository.NotificationRepository;
import tn.isims.oliveconnect.service.PerformanceService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RoleAccessSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoSpyBean
    private MongoTemplate mongoTemplate;

    @MockitoBean
    private GridFsTemplate gridFsTemplate;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private RoleConfigRepository roleConfigRepository;

    @MockitoBean
    private DroitRepository droitRepository;

    @MockitoBean
    private VergerRepository vergerRepository;

    @MockitoBean
    private IndicateurRepository indicateurRepository;

    @MockitoBean
    private CollecteRepository collecteRepository;

    @MockitoBean
    private ReceptionPressoirRepository receptionPressoirRepository;

    @MockitoBean
    private AlerteRepository alerteRepository;

    @MockitoBean
    private DemandeRecolteRepository demandeRecolteRepository;

    @MockitoBean
    private PressoirRepository pressoirRepository;

    @MockitoBean
    private RessourceRepository ressourceRepository;

    @MockitoBean
    private TourneeRepository tourneeRepository;

    @MockitoBean
    private VarieteRepository varieteRepository;

    @MockitoBean
    private NotificationRepository notificationRepository;

    @MockitoBean
    private PerformanceService performanceService;

    @Test
    void unauthenticatedRequestsAreRejectedWith401() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/performances"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/vergers"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/tournees"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidCredentialsAndInvalidOrExpiredJwtAreRejectedWith401() throws Exception {
        when(userRepository.findByEmail("absent@oliveconnect.tn")).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"absent@oliveconnect.tn\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());

        User expiredUser = new User("Test", "Expired", "expired@oliveconnect.tn", "unused", Role.AGRICULTEUR);
        expiredUser.setId("expired-1");
        String expiredToken = new JwtService(
                "oliveconnect-test-only-jwt-secret-key-minimum-32-chars", -1L).generateToken(expiredUser);

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void agriculteurCannotCreateOrManageUsersAndDashboardDependsOnDroits() throws Exception {
        User farmer = new User("Trabelsi", "Karim", "farmer@oliveconnect.tn",
                passwordEncoder.encode("Olive123!"), Role.AGRICULTEUR);
        farmer.setId("f-1");
        farmer.setActif(true);

        when(userRepository.findByEmail("farmer@oliveconnect.tn")).thenReturn(Optional.of(farmer));
        when(roleConfigRepository.findById("AGRICULTEUR"))
                .thenReturn(Optional.of(new RoleConfig("AGRICULTEUR", "Agriculteur",
                        List.of("CONSULTER_SES_VERGERS"))));

        String token = jwtService.generateToken(farmer);

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"X\",\"prenom\":\"Y\",\"email\":\"x@y.tn\",\"password\":\"Password123!\",\"role\":\"AGRICULTEUR\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/performances")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        ObjectId farmerOid = new ObjectId();
        Document farmerDocument = new Document("_id", farmerOid)
                .append("email", "farmer@oliveconnect.tn")
                .append("role", "AGRICULTEUR")
                .append("actif", true);
        doReturn(farmerDocument).when(mongoTemplate).findOne(any(), eq(Document.class), eq("utilisateurs"));
        Verger sample = Verger.builder()
                .id(new ObjectId())
                .code("V-1")
                .nom("Mon Verger")
                .actif(true)
                .agriculteurId(farmerOid)
                .superficie(5.0)
                .nbArbres(120)
                .statut(StatutVergerInfo.builder()
                        .valeur(StatutVerger.MATURE)
                        .source(SourceStatutVerger.INITIAL)
                        .campagne("2026-2027")
                        .date(Instant.now())
                        .build())
                .localisation(new GeoJsonPoint(10.76, 34.74))
                .parcelles(List.of())
                .build();

        when(vergerRepository.findByAgriculteurId(farmerOid)).thenReturn(List.of(sample));
        when(userRepository.findAll()).thenReturn(List.of(farmer));

        mockMvc.perform(get("/api/vergers")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        when(roleConfigRepository.findById("AGRICULTEUR"))
                .thenReturn(Optional.of(new RoleConfig("AGRICULTEUR", "Agriculteur",
                        List.of("CONSULTER_SES_VERGERS", "CONSULTER_TABLEAU_BORD"))));
        when(roleConfigRepository.findAll())
                .thenReturn(List.of(new RoleConfig("AGRICULTEUR", "Agriculteur",
                        List.of("CONSULTER_SES_VERGERS", "CONSULTER_TABLEAU_BORD"))));

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/performances")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        verify(performanceService, never()).getPerformances(any(), any(), any());
    }

    @Test
    void administrateurCanManageUsersAndRoles() throws Exception {
        User admin = new User("Ben Salah", "Amira", "admin@oliveconnect.tn",
                passwordEncoder.encode("Admin123!"), Role.ADMINISTRATEUR);
        admin.setId("a-1");
        admin.setActif(true);

        when(userRepository.findByEmail("admin@oliveconnect.tn")).thenReturn(Optional.of(admin));
        RoleConfig adminRole = new RoleConfig("ADMINISTRATEUR", "Administrateur", Role.ADMINISTRATEUR.getDefaultDroits());
        when(roleConfigRepository.findById("ADMINISTRATEUR")).thenReturn(Optional.of(adminRole));
        when(roleConfigRepository.findAll()).thenReturn(List.of(adminRole));
        when(userRepository.findAll()).thenReturn(List.of(admin));

        String token = jwtService.generateToken(admin);

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("admin@oliveconnect.tn"));

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMINISTRATEUR"));
    }

    @Test
    void corsPreflightAndLoginFromRenderOriginWorkAndDatabaseErrorReturns503() throws Exception {
        String renderOrigin = "https://oliveconnect-nginx.onrender.com";

        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", renderOrigin)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type,Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", renderOrigin))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));

        mockMvc.perform(options("/api/vergers")
                        .header("Origin", renderOrigin)
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", renderOrigin));

        User admin = new User("Ben Salah", "Amira", "admin@oliveconnect.tn",
                passwordEncoder.encode("Admin123!"), Role.ADMINISTRATEUR);
        admin.setId("a-1");
        admin.setActif(true);

        when(userRepository.findByEmail("admin@oliveconnect.tn")).thenReturn(Optional.of(admin));
        when(roleConfigRepository.findById("ADMINISTRATEUR"))
                .thenReturn(Optional.of(new RoleConfig("ADMINISTRATEUR", "Administrateur", Role.ADMINISTRATEUR.getDefaultDroits())));

        mockMvc.perform(post("/api/auth/login")
                        .header("Origin", renderOrigin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@oliveconnect.tn\",\"password\":\"Admin123!\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", renderOrigin))
                .andExpect(jsonPath("$.token").isNotEmpty());

        String token = jwtService.generateToken(admin);
        mockMvc.perform(get("/api/auth/me")
                        .header("Origin", renderOrigin)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", renderOrigin))
                .andExpect(jsonPath("$.user.role").value("ADMINISTRATEUR"));

        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", "https://attacker.invalid")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());

        when(userRepository.findByEmail("dbdown@oliveconnect.tn"))
                .thenThrow(new DataAccessResourceFailureException("MongoDB Atlas unreachable"));

        mockMvc.perform(post("/api/auth/login")
                        .header("Origin", renderOrigin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"dbdown@oliveconnect.tn\",\"password\":\"Admin123!\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Access-Control-Allow-Origin", renderOrigin))
                .andExpect(jsonPath("$.status").value("503"));
    }
}
