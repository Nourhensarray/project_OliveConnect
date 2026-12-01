package tn.isims.oliveconnect.service;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.isims.oliveconnect.dto.DemandeRecolteCreateRequest;
import tn.isims.oliveconnect.dto.DemandeRecolteResponse;
import tn.isims.oliveconnect.dto.VergerOptionResponse;
import tn.isims.oliveconnect.entity.DemandeRecolte;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.StatutDemande;
import tn.isims.oliveconnect.entity.TypeNotification;
import tn.isims.oliveconnect.entity.TypeRecolte;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ForbiddenOperationException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;
import tn.isims.oliveconnect.repository.DemandeRecolteRepository;
import tn.isims.oliveconnect.repository.VergerRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemandeRecolteServiceTest {

    @Mock
    private DemandeRecolteRepository demandeRecolteRepository;

    @Mock
    private VergerRepository vergerRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private DemandeRecolteService demandeRecolteService;

    private ObjectId agriculteurId;
    private ObjectId vergerId;
    private Verger vergerActif;

    @BeforeEach
    void setUp() {
        agriculteurId = new ObjectId();
        vergerId = new ObjectId();
        vergerActif = Verger.builder()
                .id(vergerId)
                .code("VRG-001")
                .nom("Oliviers du Sud")
                .actif(true)
                .agriculteurId(agriculteurId)
                .superficie(12.5)
                .nbArbres(450)
                .build();
    }

    @Test
    void declarerRecolte_nominal_creeDemandeEtNotifieResponsable() {
        LocalDate demain = LocalDate.now(ZoneOffset.UTC).plusDays(2);
        DemandeRecolteCreateRequest request = new DemandeRecolteCreateRequest(
                vergerId.toHexString(),
                TypeRecolte.URGENTE,
                demain,
                2500.0,
                "https://cdn.olive.tn/photo1.jpg",
                "Olives tres mures"
        );

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.findById(vergerId)).thenReturn(Optional.of(vergerActif));
        when(demandeRecolteRepository.existsByNumeroSuivi(anyString())).thenReturn(false);
        when(demandeRecolteRepository.save(any(DemandeRecolte.class))).thenAnswer(inv -> {
            DemandeRecolte d = inv.getArgument(0);
            d.setId(new ObjectId());
            return d;
        });

        DemandeRecolteResponse response = demandeRecolteService.declarerRecolte(request);

        assertThat(response.id()).isNotNull();
        assertThat(response.numeroSuivi()).startsWith("DR-");
        assertThat(response.type()).isEqualTo(TypeRecolte.URGENTE);
        assertThat(response.dateSouhaitee()).isEqualTo(demain);
        assertThat(response.quantiteEstimee()).isEqualTo(2500.0);
        assertThat(response.statut()).isEqualTo(StatutDemande.SOUMISE);
        assertThat(response.agriculteurId()).isEqualTo(agriculteurId.toHexString());
        assertThat(response.verger().id()).isEqualTo(vergerId.toHexString());
        assertThat(response.verger().code()).isEqualTo("VRG-001");
        assertThat(response.verger().nom()).isEqualTo("Oliviers du Sud");

        ArgumentCaptor<DemandeRecolte> savedCaptor = ArgumentCaptor.forClass(DemandeRecolte.class);
        verify(demandeRecolteRepository).save(savedCaptor.capture());
        assertThat(savedCaptor.getValue().getMotifRefus()).isNull();
        assertThat(savedCaptor.getValue().getTraiteParId()).isNull();

        verify(notificationService).notifierRole(
                eq(Role.RESPONSABLE_COLLECTE),
                eq(TypeNotification.DEMANDE),
                anyString(),
                eq("demandes_recolte"),
                eq(savedCaptor.getValue().getId())
        );
    }

    @Test
    void declarerRecolte_vergerInexistant_lanceNotFound() {
        LocalDate demain = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        DemandeRecolteCreateRequest request = new DemandeRecolteCreateRequest(
                vergerId.toHexString(), TypeRecolte.PLANIFIEE, demain, 500.0, null, null
        );

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.findById(vergerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> demandeRecolteService.declarerRecolte(request))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(demandeRecolteRepository, notificationService);
    }

    @Test
    void declarerRecolte_vergerAutreAgriculteur_lanceForbidden() {
        vergerActif.setAgriculteurId(new ObjectId());
        LocalDate demain = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        DemandeRecolteCreateRequest request = new DemandeRecolteCreateRequest(
                vergerId.toHexString(), TypeRecolte.PLANIFIEE, demain, null, null, null
        );

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.findById(vergerId)).thenReturn(Optional.of(vergerActif));

        assertThatThrownBy(() -> demandeRecolteService.declarerRecolte(request))
                .isInstanceOf(ForbiddenOperationException.class);
        verifyNoInteractions(demandeRecolteRepository, notificationService);
    }

    @Test
    void declarerRecolte_vergerInactif_lanceValidation() {
        vergerActif.setActif(false);
        LocalDate demain = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        DemandeRecolteCreateRequest request = new DemandeRecolteCreateRequest(
                vergerId.toHexString(), TypeRecolte.PLANIFIEE, demain, null, null, null
        );

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.findById(vergerId)).thenReturn(Optional.of(vergerActif));

        assertThatThrownBy(() -> demandeRecolteService.declarerRecolte(request))
                .isInstanceOf(BusinessValidationException.class);
        verifyNoInteractions(demandeRecolteRepository, notificationService);
    }

    @Test
    void declarerRecolte_datePassee_lanceValidation() {
        LocalDate hier = LocalDate.now(ZoneOffset.UTC).minusDays(1);
        DemandeRecolteCreateRequest request = new DemandeRecolteCreateRequest(
                vergerId.toHexString(), TypeRecolte.PLANIFIEE, hier, 100.0, null, null
        );

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);

        assertThatThrownBy(() -> demandeRecolteService.declarerRecolte(request))
                .isInstanceOf(BusinessValidationException.class);
        verifyNoInteractions(vergerRepository, demandeRecolteRepository, notificationService);
    }

    @Test
    void declarerRecolte_vergerIdInvalide_lanceValidation() {
        LocalDate demain = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        DemandeRecolteCreateRequest request = new DemandeRecolteCreateRequest(
                "not-an-object-id", TypeRecolte.PLANIFIEE, demain, null, null, null
        );

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);

        assertThatThrownBy(() -> demandeRecolteService.declarerRecolte(request))
                .isInstanceOf(BusinessValidationException.class);
        verifyNoInteractions(vergerRepository, demandeRecolteRepository, notificationService);
    }

    @Test
    void listerMesDemandesEtVergers_filtreSurAgriculteurConnecte() {
        DemandeRecolte demande = DemandeRecolte.builder()
                .id(new ObjectId())
                .numeroSuivi("DR-20261201-ABC123")
                .type(TypeRecolte.PLANIFIEE)
                .dateSouhaitee(Instant.now())
                .statut(StatutDemande.SOUMISE)
                .dateDeclaration(Instant.now())
                .agriculteurId(agriculteurId)
                .build();

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(demandeRecolteRepository.findByAgriculteurIdOrderByDateDeclarationDesc(agriculteurId))
                .thenReturn(List.of(demande));
        when(vergerRepository.findByAgriculteurIdAndActifTrue(agriculteurId))
                .thenReturn(List.of(vergerActif));

        List<DemandeRecolteResponse> demandes = demandeRecolteService.listerMesDemandes();
        List<VergerOptionResponse> vergers = demandeRecolteService.listerMesVergersActifs();

        assertThat(demandes).hasSize(1);
        assertThat(demandes.get(0).numeroSuivi()).isEqualTo("DR-20261201-ABC123");
        assertThat(vergers).hasSize(1);
        assertThat(vergers.get(0).code()).isEqualTo("VRG-001");
    }
}
