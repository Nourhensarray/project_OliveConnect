package tn.isims.oliveconnect.service;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.stubbing.Answer;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import tn.isims.oliveconnect.dto.ReceptionPressoirRequest;
import tn.isims.oliveconnect.entity.*;
import tn.isims.oliveconnect.exception.BusinessValidationException;
import tn.isims.oliveconnect.exception.ConflictException;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReceptionPressoirServiceTest {
    @Mock MongoTemplate mongo;
    @Mock CurrentUserService currentUser;
    @Mock NotificationService notifications;
    ReceptionPressoirService service;
    ObjectId rpId = new ObjectId(); ObjectId pressoirId = new ObjectId();
    ObjectId tourneeId = new ObjectId(); ObjectId benneId = new ObjectId();

    private CapacitePressoirService capaciteService() { return new CapacitePressoirService(mongo, currentUser); }

    @BeforeEach void setUp() {
        service = new ReceptionPressoirService(mongo, currentUser, notifications);
        lenient().when(currentUser.getCurrentUserId(Role.RESPONSABLE_PRESSOIR)).thenReturn(rpId);
        lenient().when(mongo.findById(rpId, Document.class, "utilisateurs")).thenReturn(new Document("_id", rpId).append("pressoirId", pressoirId));
        RefRessource refBenne = new RefRessource(benneId, "B-01", "Benne", TypeRessource.BENNE);
        Affectation affectation = new Affectation(); affectation.setRessource(refBenne);
        Tournee tournee = Tournee.builder().id(tourneeId).code("T-01").statut(StatutTournee.DEMARREE)
                .pressoir(new RefPressoir(pressoirId, "P-01", "Pressoir"))
                .affectations(List.of(affectation)).build();
        lenient().when(mongo.findById(tourneeId, Tournee.class)).thenReturn(tournee);
        lenient().when(mongo.findById(benneId, Document.class, "ressources"))
                .thenReturn(new Document("_id", benneId).append("type", "BENNE").append("code", "B-01").append("capaciteMax", 1000));
        lenient().when(mongo.exists(any(Query.class), eq(ReceptionPressoir.class))).thenReturn(false);
    }

    @Test void calculeLeRemplissageSurLaQuantiteChargeeEtAlerteSurGrandEcart() {
        when(mongo.save(any(ReceptionPressoir.class))).thenAnswer(inv -> { ReceptionPressoir r=inv.getArgument(0); r.setId(new ObjectId().toHexString()); return r; });
        ReceptionPressoirRequest request = new ReceptionPressoirRequest(tourneeId.toHexString(), benneId.toHexString(), 900.0, 800.0, QualiteOlive.BONNE, null);
        var response = service.enregistrer(request);
        assertEquals(0.8, response.tauxRemplissage());
        assertTrue(response.ecartImportant());
        verify(notifications).notifier(eq(null), eq(TypeNotification.RECEPTION), anyString(), eq("receptions_pressoir"), any(ObjectId.class));
    }

    @Test void refuseUneQuantiteQuiDepasseLaCapaciteDeBenne() {
        ReceptionPressoirRequest request = new ReceptionPressoirRequest(tourneeId.toHexString(), benneId.toHexString(), 1200.0, 1200.0, QualiteOlive.BONNE, null);
        assertThrows(BusinessValidationException.class, () -> service.enregistrer(request));
        verify(mongo, never()).save(any(ReceptionPressoir.class));
    }

    @Test void empecheUneReceptionEnDouble() {
        when(mongo.exists(any(Query.class), eq(ReceptionPressoir.class))).thenReturn(true);
        ReceptionPressoirRequest request = new ReceptionPressoirRequest(tourneeId.toHexString(), benneId.toHexString(), 900.0, 800.0, QualiteOlive.EXTRA, null);
        assertThrows(ConflictException.class, () -> service.enregistrer(request));
        verify(mongo, never()).save(any(ReceptionPressoir.class));
    }

    @Test void capaciteDisponibleNeDepassePasCapaciteJournaliere() {
        Pressoir pressoir = Pressoir.builder().id(pressoirId).capaciteJournaliere(5000.0).build();
        when(mongo.findById(pressoirId, Pressoir.class)).thenReturn(pressoir);
        when(currentUser.getCurrentUserId(Role.RESPONSABLE_PRESSOIR)).thenReturn(rpId);
        assertThrows(BusinessValidationException.class, () -> capaciteService().enregistrer(
                new tn.isims.oliveconnect.dto.CapacitePressoirRequest(java.time.Instant.now(), 6000.0)));
        verify(mongo, never()).findAndModify(any(), any(), any(), eq(CapacitePressoir.class));
    }
}
