package tn.isims.oliveconnect.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.isims.oliveconnect.config.F1F3SecurityConfig;
import tn.isims.oliveconnect.dto.DemandeRecolteCreateRequest;
import tn.isims.oliveconnect.dto.DemandeRecolteResponse;
import tn.isims.oliveconnect.dto.RefVergerDto;
import tn.isims.oliveconnect.dto.VergerOptionResponse;
import tn.isims.oliveconnect.entity.StatutDemande;
import tn.isims.oliveconnect.entity.TypeRecolte;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.F1F3ExceptionHandler;
import tn.isims.oliveconnect.exception.ForbiddenOperationException;
import tn.isims.oliveconnect.service.DemandeRecolteService;
import tn.isims.oliveconnect.repository.RoleConfigRepository;
import tn.isims.oliveconnect.repository.UserRepository;
import tn.isims.oliveconnect.security.JwtService;
import tn.isims.oliveconnect.security.CustomUserDetailsService;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DemandeRecolteController.class)
@ActiveProfiles("test")
@Import({
        F1F3SecurityConfig.class,
        F1F3ExceptionHandler.class,
        JwtService.class,
        CustomUserDetailsService.class
})
class DemandeRecolteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DemandeRecolteService demandeRecolteService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private RoleConfigRepository roleConfigRepository;

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void declarerRecolte_agriculteur_retourne201() throws Exception {
        LocalDate dateSouhaitee = LocalDate.now().plusDays(3);
        DemandeRecolteResponse response = new DemandeRecolteResponse(
                "674c1234567890abcdef1234",
                "DR-20261201-XYZ789",
                TypeRecolte.PLANIFIEE,
                dateSouhaitee,
                1500.0,
                null,
                "Acces facile par piste",
                StatutDemande.SOUMISE,
                null,
                Instant.now(),
                "674c00000000000000000001",
                new RefVergerDto("674c00000000000000000002", "VRG-01", "Sfax Nord")
        );

        when(demandeRecolteService.declarerRecolte(any(DemandeRecolteCreateRequest.class)))
                .thenReturn(response);

        String body = """
                {
                  "vergerId": "674c00000000000000000002",
                  "type": "PLANIFIEE",
                  "dateSouhaitee": "%s",
                  "quantiteEstimee": 1500.0,
                  "remarque": "Acces facile par piste"
                }
                """.formatted(dateSouhaitee);

        mockMvc.perform(post("/api/demandes-recolte")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroSuivi").value("DR-20261201-XYZ789"))
                .andExpect(jsonPath("$.statut").value("SOUMISE"))
                .andExpect(jsonPath("$.verger.code").value("VRG-01"));
    }

    @Test
    @WithMockUser(username = "chef@olive.tn", roles = "CHEF_EQUIPE")
    void declarerRecolte_mauvaisRole_retourne403() throws Exception {
        String body = """
                {
                  "vergerId": "674c00000000000000000002",
                  "type": "PLANIFIEE",
                  "dateSouhaitee": "%s"
                }
                """.formatted(LocalDate.now().plusDays(1));

        mockMvc.perform(post("/api/demandes-recolte")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void declarerRecolte_nonAuthentifie_retourne401() throws Exception {
        String body = """
                {
                  "vergerId": "674c00000000000000000002",
                  "type": "PLANIFIEE",
                  "dateSouhaitee": "%s"
                }
                """.formatted(LocalDate.now().plusDays(1));

        mockMvc.perform(post("/api/demandes-recolte")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void declarerRecolte_accesCroiseVergerAutreAgriculteur_retourne403() throws Exception {
        when(demandeRecolteService.declarerRecolte(any()))
                .thenThrow(new ForbiddenOperationException("Ce verger ne vous appartient pas"));

        String body = """
                {
                  "vergerId": "674c00000000000000000002",
                  "type": "URGENTE",
                  "dateSouhaitee": "%s"
                }
                """.formatted(LocalDate.now().plusDays(1));

        mockMvc.perform(post("/api/demandes-recolte")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Ce verger ne vous appartient pas"));
    }

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void declarerRecolte_datePasseeOuInvalide_retourne422() throws Exception {
        when(demandeRecolteService.declarerRecolte(any()))
                .thenThrow(new BusinessValidationException("La date souhaitee ne peut pas etre passee"));

        String body = """
                {
                  "vergerId": "674c00000000000000000002",
                  "type": "PLANIFIEE",
                  "dateSouhaitee": "%s"
                }
                """.formatted(LocalDate.now().minusDays(2));

        mockMvc.perform(post("/api/demandes-recolte")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void declarerRecolte_beanValidationInvalide_retourne422() throws Exception {
        String body = """
                {
                  "vergerId": "",
                  "type": "PLANIFIEE",
                  "dateSouhaitee": "%s",
                  "quantiteEstimee": -10
                }
                """.formatted(LocalDate.now().plusDays(1));

        mockMvc.perform(post("/api/demandes-recolte")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.details.vergerId").exists())
                .andExpect(jsonPath("$.details.quantiteEstimee").exists());
    }

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void listerMesVergersEtDemandes_agriculteur_retourne200() throws Exception {
        when(demandeRecolteService.listerMesVergersActifs()).thenReturn(List.of(
                new VergerOptionResponse("674c00000000000000000002", "VRG-01", "Sfax Nord", 5.0, 120)
        ));
        when(demandeRecolteService.listerMesDemandes()).thenReturn(List.of());

        mockMvc.perform(get("/api/demandes-recolte/mes-vergers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("VRG-01"));

        mockMvc.perform(get("/api/demandes-recolte/mes-demandes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(username = "rc@olive.tn", roles = "RESPONSABLE_COLLECTE")
    void listerMesDemandes_mauvaisRole_retourne403() throws Exception {
        mockMvc.perform(get("/api/demandes-recolte/mes-demandes"))
                .andExpect(status().isForbidden());
    }
}
