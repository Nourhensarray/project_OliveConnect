package tn.isims.oliveconnect.service;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.query.Query;
import tn.isims.oliveconnect.dto.LocalisationDto;
import tn.isims.oliveconnect.dto.ParcelleRequest;
import tn.isims.oliveconnect.dto.VergerResponse;
import tn.isims.oliveconnect.dto.VergerSaveRequest;
import tn.isims.oliveconnect.entity.Parcelle;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.SourceStatutVerger;
import tn.isims.oliveconnect.entity.StatutVerger;
import tn.isims.oliveconnect.entity.StatutVergerInfo;
import tn.isims.oliveconnect.entity.TypeOlive;
import tn.isims.oliveconnect.entity.Variete;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ConflictException;
import tn.isims.oliveconnect.exception.ForbiddenOperationException;
import tn.isims.oliveconnect.exception.ResourceNotFoundException;
import tn.isims.oliveconnect.repository.VarieteRepository;
import tn.isims.oliveconnect.repository.VergerRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VergerServiceTest {

    @Mock
    private VergerRepository vergerRepository;

    @Mock
    private VarieteRepository varieteRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private MongoTemplate mongoTemplate;

    @InjectMocks
    private VergerService vergerService;

    private ObjectId agriculteurId;
    private ObjectId varieteId;
    private Variete varieteChetoui;

    @BeforeEach
    void setUp() {
        agriculteurId = new ObjectId();
        varieteId = new ObjectId();
        varieteChetoui = Variete.builder()
                .id(varieteId)
                .code("CHET")
                .nom("Chetoui")
                .typeOlive(TypeOlive.HUILE)
                .build();
    }

    @Test
    void creerVerger_nominal_calculeTotauxEtSauvegarde() {
        VergerSaveRequest request = new VergerSaveRequest(
                " VRG-101 ",
                " Verger El Manar ",
                new LocalisationDto(10.76, 34.74),
                List.of(
                        new ParcelleRequest("PAR-101-A", 2.5, 100, varieteId.toHexString()),
                        new ParcelleRequest("PAR-101-B", 3.25, 150, varieteId.toHexString())
                ),
                StatutVerger.MATURE,
                "2026-2027",
                4200.0
        );

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.existsByCode("VRG-101")).thenReturn(false);
        when(varieteRepository.findById(varieteId)).thenReturn(Optional.of(varieteChetoui));
        when(mongoTemplate.findOne(any(Query.class), eq(Verger.class))).thenReturn(null);
        when(vergerRepository.save(any(Verger.class))).thenAnswer(inv -> {
            Verger v = inv.getArgument(0);
            v.setId(new ObjectId());
            return v;
        });

        VergerResponse response = vergerService.creerVerger(request);

        assertThat(response.id()).isNotNull();
        assertThat(response.code()).isEqualTo("VRG-101");
        assertThat(response.nom()).isEqualTo("Verger El Manar");
        assertThat(response.actif()).isTrue();
        assertThat(response.superficie()).isEqualTo(5.75);
        assertThat(response.nbArbres()).isEqualTo(250);
        assertThat(response.localisation().longitude()).isEqualTo(10.76);
        assertThat(response.localisation().latitude()).isEqualTo(34.74);
        assertThat(response.parcelles()).hasSize(2);
        assertThat(response.statut().valeur()).isEqualTo(StatutVerger.MATURE);
        assertThat(response.statut().source()).isEqualTo(SourceStatutVerger.INITIAL);
        assertThat(response.statut().campagne()).isEqualTo("2026-2027");
        assertThat(response.rendementEstime()).isEqualTo(4200.0);

        ArgumentCaptor<Verger> captor = ArgumentCaptor.forClass(Verger.class);
        verify(vergerRepository).save(captor.capture());
        assertThat(captor.getValue().getLocalisation()).isEqualTo(new GeoJsonPoint(10.76, 34.74));
    }

    @Test
    void creerVerger_codeExistant_lanceConflict() {
        VergerSaveRequest request = buildSampleRequest("VRG-DUP", "PAR-1");
        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.existsByCode("VRG-DUP")).thenReturn(true);

        assertThatThrownBy(() -> vergerService.creerVerger(request))
                .isInstanceOf(ConflictException.class);
        verifyNoInteractions(varieteRepository);
    }

    @Test
    void creerVerger_codeParcelleDoublonInterne_lanceConflict() {
        VergerSaveRequest request = new VergerSaveRequest(
                "VRG-200",
                "Verger Test",
                new LocalisationDto(10.5, 34.5),
                List.of(
                        new ParcelleRequest("PAR-SAME", 1.5, 50, varieteId.toHexString()),
                        new ParcelleRequest("PAR-SAME", 2.0, 60, varieteId.toHexString())
                ),
                null,
                null,
                null
        );

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.existsByCode("VRG-200")).thenReturn(false);
        when(varieteRepository.findById(varieteId)).thenReturn(Optional.of(varieteChetoui));

        assertThatThrownBy(() -> vergerService.creerVerger(request))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void creerVerger_codeParcelleDejaUtiliseEnBase_lanceConflict() {
        VergerSaveRequest request = buildSampleRequest("VRG-201", "PAR-USED");
        Verger autreVerger = Verger.builder()
                .id(new ObjectId())
                .parcelles(List.of(Parcelle.builder().code("PAR-USED").build()))
                .build();

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.existsByCode("VRG-201")).thenReturn(false);
        when(varieteRepository.findById(varieteId)).thenReturn(Optional.of(varieteChetoui));
        when(mongoTemplate.findOne(any(Query.class), eq(Verger.class))).thenReturn(autreVerger);

        assertThatThrownBy(() -> vergerService.creerVerger(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("PAR-USED");
    }

    @Test
    void creerVerger_varieteInexistante_lanceNotFound() {
        VergerSaveRequest request = buildSampleRequest("VRG-202", "PAR-202");

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.existsByCode("VRG-202")).thenReturn(false);
        when(varieteRepository.findById(varieteId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vergerService.creerVerger(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void creerVerger_parcellesVides_lanceValidation() {
        VergerSaveRequest request = new VergerSaveRequest(
                "VRG-203",
                "Verger Sans Parcelle",
                new LocalisationDto(10.5, 34.5),
                List.of(),
                null,
                null,
                null
        );

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.existsByCode("VRG-203")).thenReturn(false);

        assertThatThrownBy(() -> vergerService.creerVerger(request))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    void modifierVerger_nominal_metAJourChampsEtTotaux() {
        ObjectId vergerId = new ObjectId();
        Verger existing = Verger.builder()
                .id(vergerId)
                .code("VRG-OLD")
                .nom("Ancien Nom")
                .actif(true)
                .agriculteurId(agriculteurId)
                .statut(StatutVergerInfo.builder()
                        .valeur(StatutVerger.NON_MUR)
                        .source(SourceStatutVerger.INITIAL)
                        .campagne("2026-2027")
                        .date(Instant.now())
                        .build())
                .build();

        VergerSaveRequest request = new VergerSaveRequest(
                "VRG-NEW",
                "Nouveau Nom",
                new LocalisationDto(10.8, 34.8),
                List.of(new ParcelleRequest("PAR-NEW-1", 6.0, 220, varieteId.toHexString())),
                null,
                null,
                3100.0
        );

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.findById(vergerId)).thenReturn(Optional.of(existing));
        when(vergerRepository.existsByCodeAndIdNot("VRG-NEW", vergerId)).thenReturn(false);
        when(varieteRepository.findById(varieteId)).thenReturn(Optional.of(varieteChetoui));
        when(mongoTemplate.findOne(any(Query.class), eq(Verger.class))).thenReturn(null);
        when(vergerRepository.save(any(Verger.class))).thenAnswer(inv -> inv.getArgument(0));

        VergerResponse response = vergerService.modifierVerger(vergerId.toHexString(), request);

        assertThat(response.code()).isEqualTo("VRG-NEW");
        assertThat(response.nom()).isEqualTo("Nouveau Nom");
        assertThat(response.superficie()).isEqualTo(6.0);
        assertThat(response.nbArbres()).isEqualTo(220);
        assertThat(response.rendementEstime()).isEqualTo(3100.0);
    }

    @Test
    void modifierVerger_autreAgriculteur_lanceForbidden() {
        ObjectId vergerId = new ObjectId();
        Verger existing = Verger.builder()
                .id(vergerId)
                .actif(true)
                .agriculteurId(new ObjectId())
                .build();

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.findById(vergerId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> vergerService.modifierVerger(vergerId.toHexString(), buildSampleRequest("VRG-X", "PAR-X")))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void modifierVerger_vergerAnnule_lanceConflict() {
        ObjectId vergerId = new ObjectId();
        Verger existing = Verger.builder()
                .id(vergerId)
                .actif(false)
                .agriculteurId(agriculteurId)
                .build();

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.findById(vergerId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> vergerService.modifierVerger(vergerId.toHexString(), buildSampleRequest("VRG-X", "PAR-X")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void annulerVerger_nominal_passeActifAFalse() {
        ObjectId vergerId = new ObjectId();
        Verger existing = Verger.builder()
                .id(vergerId)
                .code("VRG-01")
                .nom("Sfax")
                .actif(true)
                .agriculteurId(agriculteurId)
                .build();

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.findById(vergerId)).thenReturn(Optional.of(existing));
        when(vergerRepository.save(any(Verger.class))).thenAnswer(inv -> inv.getArgument(0));

        VergerResponse response = vergerService.annulerVerger(vergerId.toHexString());

        assertThat(response.actif()).isFalse();
        verify(vergerRepository).save(existing);
    }

    @Test
    void annulerVerger_dejaAnnule_lanceConflict() {
        ObjectId vergerId = new ObjectId();
        Verger existing = Verger.builder()
                .id(vergerId)
                .actif(false)
                .agriculteurId(agriculteurId)
                .build();

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.findById(vergerId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> vergerService.annulerVerger(vergerId.toHexString()))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void consulterVerger_idInvalide_lanceValidation() {
        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);

        assertThatThrownBy(() -> vergerService.consulterVerger("invalid-id"))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    void listerMesVergers_filtreActifTrueEtFalse() {
        Verger actif = Verger.builder().id(new ObjectId()).code("VRG-A").actif(true).agriculteurId(agriculteurId).build();
        Verger inactif = Verger.builder().id(new ObjectId()).code("VRG-I").actif(false).agriculteurId(agriculteurId).build();

        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(agriculteurId);
        when(vergerRepository.findByAgriculteurIdAndActifTrue(agriculteurId)).thenReturn(List.of(actif));
        when(vergerRepository.findByAgriculteurId(agriculteurId)).thenReturn(List.of(actif, inactif));

        assertThat(vergerService.listerMesVergers(true)).extracting(VergerResponse::code).containsExactly("VRG-A");
        assertThat(vergerService.listerMesVergers(false)).extracting(VergerResponse::code).containsExactly("VRG-I");
        assertThat(vergerService.listerMesVergers(null)).extracting(VergerResponse::code).containsExactly("VRG-A", "VRG-I");
    }

    private VergerSaveRequest buildSampleRequest(String code, String parcelleCode) {
        return new VergerSaveRequest(
                code,
                "Verger Sample",
                new LocalisationDto(10.76, 34.74),
                List.of(new ParcelleRequest(parcelleCode, 3.0, 120, varieteId.toHexString())),
                StatutVerger.NON_MUR,
                "2026-2027",
                null
        );
    }
}
