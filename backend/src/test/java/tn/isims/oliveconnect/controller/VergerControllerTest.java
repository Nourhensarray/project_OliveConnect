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
import tn.isims.oliveconnect.dto.LocalisationDto;
import tn.isims.oliveconnect.dto.ParcelleResponse;
import tn.isims.oliveconnect.dto.RefVarieteDto;
import tn.isims.oliveconnect.dto.StatutVergerDto;
import tn.isims.oliveconnect.dto.VergerResponse;
import tn.isims.oliveconnect.dto.VergerSaveRequest;
import tn.isims.oliveconnect.dto.VergerCartePubliqueResponse;
import tn.isims.oliveconnect.entity.SourceStatutVerger;
import tn.isims.oliveconnect.entity.StatutVerger;
import tn.isims.oliveconnect.entity.TypeOlive;
import tn.isims.oliveconnect.exception.ConflictException;
import tn.isims.oliveconnect.exception.F1F3ExceptionHandler;
import tn.isims.oliveconnect.exception.ForbiddenOperationException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;
import tn.isims.oliveconnect.service.VergerService;
import tn.isims.oliveconnect.repository.RoleConfigRepository;
import tn.isims.oliveconnect.repository.UserRepository;
import tn.isims.oliveconnect.security.JwtService;
import tn.isims.oliveconnect.security.CustomUserDetailsService;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VergerController.class)
@ActiveProfiles("test")
@Import({
        F1F3SecurityConfig.class,
        F1F3ExceptionHandler.class,
        JwtService.class,
        CustomUserDetailsService.class
})
class VergerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VergerService vergerService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private RoleConfigRepository roleConfigRepository;

    @Test
    void cartePubliqueSansAuthentificationRetourneUnResumePublicSansDonneesPersonnelles() throws Exception {
        when(vergerService.listerPositionsCartePublique("MATURE", "CHET"))
                .thenReturn(List.of(new VergerCartePubliqueResponse(new LocalisationDto(10.76, 34.74), "MATURE", List.of("Chetoui"), 72.0)));

        mockMvc.perform(get("/api/vergers/carte/publique").param("statut", "MATURE").param("variete", "CHET"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].localisation.longitude").value(10.76))
                .andExpect(jsonPath("$[0].localisation.latitude").value(34.74))
                .andExpect(jsonPath("$[0].niveauMaturite").value(72.0))
                .andExpect(jsonPath("$[0].nom").doesNotExist());
    }

    private static final String VALID_BODY = """
            {
              "code": "VRG-01",
              "nom": "Verger Sfax Nord",
              "localisation": { "longitude": 10.76, "latitude": 34.74 },
              "parcelles": [
                {
                  "code": "PAR-01-A",
                  "superficie": 4.5,
                  "nbArbres": 150,
                  "varieteId": "674c00000000000000000099"
                }
              ],
              "statutInitial": "MATURE",
              "campagne": "2026-2027",
              "rendementEstime": 3500.0
            }
            """;

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void creerVerger_agriculteur_retourne201() throws Exception {
        when(vergerService.creerVerger(any(VergerSaveRequest.class)))
                .thenReturn(sampleResponse(true));

        mockMvc.perform(post("/api/vergers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("VRG-01"))
                .andExpect(jsonPath("$.actif").value(true))
                .andExpect(jsonPath("$.superficie").value(4.5))
                .andExpect(jsonPath("$.nbArbres").value(150));
    }

    @Test
    void creerVerger_nonAuthentifie_retourne401() throws Exception {
        mockMvc.perform(post("/api/vergers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "chef@olive.tn", roles = "CHEF_EQUIPE")
    void creerVerger_mauvaisRole_retourne403() throws Exception {
        mockMvc.perform(post("/api/vergers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void creerVerger_beanValidationInvalide_retourne422() throws Exception {
        String invalidBody = """
                {
                  "code": "",
                  "nom": "",
                  "localisation": { "longitude": 250.0, "latitude": 34.74 },
                  "parcelles": []
                }
                """;

        mockMvc.perform(post("/api/vergers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.details.code").exists())
                .andExpect(jsonPath("$.details.nom").exists())
                .andExpect(jsonPath("$.details.parcelles").exists());
    }

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void creerVerger_conflitCode_retourne409() throws Exception {
        when(vergerService.creerVerger(any()))
                .thenThrow(new ConflictException("Un verger avec ce code existe deja : VRG-01"));

        mockMvc.perform(post("/api/vergers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void modifierVerger_agriculteur_retourne200() throws Exception {
        when(vergerService.modifierVerger(eq("674c00000000000000000002"), any(VergerSaveRequest.class)))
                .thenReturn(sampleResponse(true));

        mockMvc.perform(put("/api/vergers/674c00000000000000000002")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("VRG-01"));
    }

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void modifierVerger_accesCroise_retourne403() throws Exception {
        when(vergerService.modifierVerger(eq("674c00000000000000000002"), any()))
                .thenThrow(new ForbiddenOperationException("Ce verger ne vous appartient pas"));

        mockMvc.perform(put("/api/vergers/674c00000000000000000002")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Ce verger ne vous appartient pas"));
    }

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void annulerVerger_agriculteur_retourne200() throws Exception {
        when(vergerService.annulerVerger("674c00000000000000000002"))
                .thenReturn(sampleResponse(false));

        mockMvc.perform(patch("/api/vergers/674c00000000000000000002/annuler"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actif").value(false));
    }

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void consulterVerger_introuvable_retourne404() throws Exception {
        when(vergerService.consulterVerger("674c00000000000000000002"))
                .thenThrow(new ResourceNotFoundException("Verger introuvable"));

        mockMvc.perform(get("/api/vergers/674c00000000000000000002"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(username = "farmer@olive.tn", roles = "AGRICULTEUR")
    void listerMesVergers_avecFiltreActif_retourne200() throws Exception {
        when(vergerService.listerMesVergers(true)).thenReturn(List.of(sampleResponse(true)));

        mockMvc.perform(get("/api/vergers").param("actif", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("VRG-01"));
    }

    private VergerResponse sampleResponse(boolean actif) {
        return new VergerResponse(
                "674c00000000000000000002",
                "VRG-01",
                "Verger Sfax Nord",
                actif,
                "674c00000000000000000001",
                new LocalisationDto(10.76, 34.74),
                List.of(new ParcelleResponse(
                        "PAR-01-A",
                        4.5,
                        150,
                        new RefVarieteDto("674c00000000000000000099", "CHET", "Chetoui", TypeOlive.HUILE)
                )),
                4.5,
                150,
                new StatutVergerDto(StatutVerger.MATURE, SourceStatutVerger.INITIAL, "2026-2027", Instant.now()),
                3500.0
        );
    }
}
