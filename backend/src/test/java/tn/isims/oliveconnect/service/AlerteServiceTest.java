package tn.isims.oliveconnect.service;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import tn.isims.oliveconnect.entity.Alerte;
import tn.isims.oliveconnect.entity.RefVerger;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.StatutAlerte;
import tn.isims.oliveconnect.entity.TypeAlerte;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.dto.AlerteCreateRequest;
import tn.isims.oliveconnect.dto.LocalisationDto;
import tn.isims.oliveconnect.exception.ConflictException;
import tn.isims.oliveconnect.repository.AlerteRepository;
import tn.isims.oliveconnect.repository.CollecteRepository;
import tn.isims.oliveconnect.repository.VergerRepository;
import java.time.Instant;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlerteServiceTest {
    @Mock AlerteRepository alerteRepository;
    @Mock VergerRepository vergerRepository;
    @Mock CollecteRepository collecteRepository;
    @Mock CurrentUserService currentUserService;
    @Mock NotificationService notificationService;
    @InjectMocks AlerteService service;

    @Test
    void unRenvoiAvecLeMemeIdentifiantLocalRetourneLaMemeAlerte() {
        ObjectId farmerId = new ObjectId();
        ObjectId alertId = new ObjectId();
        Alerte previous = Alerte.builder().id(alertId).clientRequestId("req-1").type(TypeAlerte.AUTRE)
                .statut(StatutAlerte.NOUVELLE).dateSignalement(Instant.now()).agriculteurId(farmerId)
                .verger(RefVerger.builder().id(new ObjectId()).code("V-01").nom("Verger").build()).build();
        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(farmerId);
        when(alerteRepository.findByClientRequestIdAndAgriculteurId("req-1", farmerId)).thenReturn(Optional.of(previous));
        var response = service.signalerAlerte(new AlerteCreateRequest(new ObjectId().toHexString(), "req-1", TypeAlerte.AUTRE,
                null, new LocalisationDto(10.7, 34.7), null, false));
        assertThat(response.id()).isEqualTo(alertId.toHexString());
        verify(alerteRepository, never()).save(any(Alerte.class));
        verify(notificationService, never()).notifierRole(any(), any(), any(), any(), any());
    }

    @Test
    void deuxEnvoisConcurrentsAvecLeMemeIdentifiantNeCreeQuUneAlerte() {
        ObjectId farmerId = new ObjectId();
        ObjectId vergerId = new ObjectId();
        Alerte existing = Alerte.builder().id(new ObjectId()).clientRequestId("req-concurrent").type(TypeAlerte.AUTRE)
                .statut(StatutAlerte.NOUVELLE).dateSignalement(Instant.now()).agriculteurId(farmerId)
                .verger(RefVerger.builder().id(vergerId).code("V-01").nom("Verger").build()).build();
        Verger verger = Verger.builder().id(vergerId).code("V-01").nom("Verger").actif(true)
                .agriculteurId(farmerId).build();
        when(currentUserService.getCurrentUserId(Role.AGRICULTEUR)).thenReturn(farmerId);
        when(alerteRepository.findByClientRequestIdAndAgriculteurId("req-concurrent", farmerId))
                .thenReturn(Optional.empty(), Optional.of(existing));
        when(vergerRepository.findById(vergerId)).thenReturn(Optional.of(verger));
        when(alerteRepository.save(any(Alerte.class))).thenThrow(new DuplicateKeyException("duplicate key"));

        var response = service.signalerAlerte(new AlerteCreateRequest(vergerId.toHexString(), "req-concurrent", TypeAlerte.AUTRE,
                null, new LocalisationDto(10.7, 34.7), null, false));

        assertThat(response.id()).isEqualTo(existing.getId().toHexString());
        verify(notificationService, never()).notifierRole(any(), any(), any(), any(), any());
    }

    @Test
    void marquerTraiteeEstUneTransitionDistincteSansCollecte() {
        ObjectId rcId = new ObjectId();
        Alerte alerte = alerte(StatutAlerte.EN_TRAITEMENT);
        when(currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE)).thenReturn(rcId);
        when(alerteRepository.findById(alerte.getId())).thenReturn(Optional.of(alerte));
        when(alerteRepository.save(alerte)).thenReturn(alerte);

        var result = service.marquerTraitee(alerte.getId().toHexString());

        assertThat(result.statut()).isEqualTo(StatutAlerte.TRAITEE);
        assertThat(result.dateTraitement()).isNotNull();
        verify(collecteRepository, never()).save(any());
        verify(notificationService).notifier(eq(alerte.getAgriculteurId()), any(), any(), any(), any());
    }

    @Test
    void clotureEstRefuseeAvantTraitement() {
        Alerte alerte = alerte(StatutAlerte.EN_TRAITEMENT);
        when(currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE)).thenReturn(new ObjectId());
        when(alerteRepository.findById(alerte.getId())).thenReturn(Optional.of(alerte));

        assertThatThrownBy(() -> service.cloturer(alerte.getId().toHexString()))
                .isInstanceOf(ConflictException.class);
        verify(alerteRepository, never()).save(any());
    }

    @Test
    void collecteUrgenteExigeUneAlertePriseEnCharge() {
        Alerte alerte = alerte(StatutAlerte.NOUVELLE);
        when(currentUserService.getCurrentUserId(Role.RESPONSABLE_COLLECTE)).thenReturn(new ObjectId());
        when(alerteRepository.findById(alerte.getId())).thenReturn(Optional.of(alerte));

        assertThatThrownBy(() -> service.genererCollecteUrgente(alerte.getId().toHexString()))
                .isInstanceOf(ConflictException.class);
        verify(collecteRepository, never()).save(any());
    }

    private Alerte alerte(StatutAlerte statut) {
        return Alerte.builder().id(new ObjectId()).type(TypeAlerte.AUTRE).urgente(false).statut(statut)
                .dateSignalement(Instant.now()).agriculteurId(new ObjectId())
                .verger(RefVerger.builder().id(new ObjectId()).code("V-01").nom("Verger").build()).build();
    }
}
