package tn.isims.oliveconnect.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import tn.isims.oliveconnect.dto.DemandeInscriptionCreateRequest;
import tn.isims.oliveconnect.dto.ValiderDemandeInscriptionRequest;
import tn.isims.oliveconnect.entity.DemandeInscription;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.StatutInscription;
import tn.isims.oliveconnect.entity.User;
import tn.isims.oliveconnect.repository.DemandeInscriptionRepository;
import tn.isims.oliveconnect.repository.UserRepository;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DemandeInscriptionServiceTest {
    @Mock DemandeInscriptionRepository demandeRepository;
    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks DemandeInscriptionService service;

    @Test void creeUneDemandeEnAttenteSansCreerUnCompte() {
        when(userRepository.existsByEmail("eya@example.tn")).thenReturn(false);
        when(demandeRepository.existsByEmailIgnoreCaseAndStatut("eya@example.tn", StatutInscription.EN_ATTENTE)).thenReturn(false);
        when(demandeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var response = service.creerDemande(new DemandeInscriptionCreateRequest("Chokri", "Eya", " Eya@Example.tn ", "  ", "Sfax"));
        assertEquals("eya@example.tn", response.email());
        assertEquals(StatutInscription.EN_ATTENTE, response.statut());
        assertNull(response.utilisateurId());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test void refuseUneAdresseDejaAssocieeAUneDemandeEnAttente() {
        when(userRepository.existsByEmail("eya@example.tn")).thenReturn(false);
        when(demandeRepository.existsByEmailIgnoreCaseAndStatut("eya@example.tn", StatutInscription.EN_ATTENTE)).thenReturn(true);
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () ->
                service.creerDemande(new DemandeInscriptionCreateRequest("Chokri", "Eya", "eya@example.tn", null, "Sfax")));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(demandeRepository, never()).save(any());
    }

    @Test void validationCreeLeCompteAgriculteurApresRevueAdmin() {
        DemandeInscription demande = new DemandeInscription(); demande.setId("d1"); demande.setNom("Chokri");
        demande.setPrenom("Eya"); demande.setEmail("eya@example.tn"); demande.setAdresseVerger("Sfax"); demande.setStatut(StatutInscription.EN_ATTENTE);
        when(demandeRepository.findById("d1")).thenReturn(Optional.of(demande));
        when(userRepository.existsByEmail("eya@example.tn")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("hashed");
        when(userRepository.save(any())).thenAnswer(invocation -> { User user = invocation.getArgument(0); user.setId("u1"); return user; });
        when(demandeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var response = service.valider("d1", new ValiderDemandeInscriptionRequest("Secret123"), "admin1");
        assertEquals(StatutInscription.VALIDEE, response.statut());
        assertEquals("admin1", response.traiteParId());
        assertEquals("u1", response.utilisateurId());
        verify(userRepository).save(argThat(user -> user.getRole() == Role.AGRICULTEUR && "hashed".equals(user.getPassword())));
    }
}
