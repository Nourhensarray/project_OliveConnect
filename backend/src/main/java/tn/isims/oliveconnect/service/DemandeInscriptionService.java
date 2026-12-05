package tn.isims.oliveconnect.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.isims.oliveconnect.dto.DemandeInscriptionResponse;
import tn.isims.oliveconnect.dto.DemandeInscriptionCreateRequest;
import tn.isims.oliveconnect.dto.RefuserDemandeInscriptionRequest;
import tn.isims.oliveconnect.dto.ValiderDemandeInscriptionRequest;
import tn.isims.oliveconnect.entity.Adhesion;
import tn.isims.oliveconnect.entity.DemandeInscription;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.StatutInscription;
import tn.isims.oliveconnect.entity.User;
import tn.isims.oliveconnect.repository.DemandeInscriptionRepository;
import tn.isims.oliveconnect.repository.UserRepository;

@Service
public class DemandeInscriptionService {

    private final DemandeInscriptionRepository demandeRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DemandeInscriptionService(
            DemandeInscriptionRepository demandeRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.demandeRepository = demandeRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<DemandeInscriptionResponse> lister(StatutInscription statut) {
        List<DemandeInscription> demandes = statut == null
                ? demandeRepository.findAll()
                : demandeRepository.findByStatutOrderByDateDemandeAsc(statut);
        return demandes.stream()
                .sorted((a, b) -> compareDates(a.getDateDemande(), b.getDateDemande()))
                .map(DemandeInscriptionService::toResponse)
                .toList();
    }

    public DemandeInscriptionResponse creerDemande(DemandeInscriptionCreateRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un compte utilise déjà cette adresse e-mail");
        }
        if (demandeRepository.existsByEmailIgnoreCaseAndStatut(email, StatutInscription.EN_ATTENTE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Une demande est déjà en attente pour cette adresse e-mail");
        }
        DemandeInscription demande = new DemandeInscription();
        demande.setNom(request.nom().trim());
        demande.setPrenom(request.prenom().trim());
        demande.setEmail(email);
        demande.setTelephone(UserMapper.trimToNull(request.telephone()));
        demande.setAdresseVerger(request.adresseVerger().trim());
        demande.setDateDemande(Instant.now());
        demande.setStatut(StatutInscription.EN_ATTENTE);
        return toResponse(demandeRepository.save(demande));
    }

    public DemandeInscriptionResponse valider(
            String id,
            ValiderDemandeInscriptionRequest request,
            String administrateurId) {
        DemandeInscription demande = trouverEnAttente(id);
        String email = demande.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un compte existe déjà avec l'adresse e-mail de cette demande");
        }

        User user = new User();
        user.setNom(demande.getNom().trim());
        user.setPrenom(demande.getPrenom().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.motDePasseInitial()));
        user.setTelephone(UserMapper.trimToNull(demande.getTelephone()));
        user.setRole(Role.AGRICULTEUR);
        user.setActif(true);
        user.setDateCreation(Instant.now());
        user.setAdhesion(UserMapper.buildAdhesion(
                Role.AGRICULTEUR, null, demande.getAdresseVerger(), (Adhesion) null));

        User compte = userRepository.save(user);
        demande.setStatut(StatutInscription.VALIDEE);
        demande.setTraiteParId(administrateurId);
        demande.setUtilisateurId(compte.getId());
        demande.setMotifRefus(null);
        return toResponse(demandeRepository.save(demande));
    }

    public DemandeInscriptionResponse refuser(
            String id,
            RefuserDemandeInscriptionRequest request,
            String administrateurId) {
        DemandeInscription demande = trouverEnAttente(id);
        demande.setStatut(StatutInscription.REFUSEE);
        demande.setMotifRefus(request.motifRefus().trim());
        demande.setTraiteParId(administrateurId);
        return toResponse(demandeRepository.save(demande));
    }

    private DemandeInscription trouverEnAttente(String id) {
        DemandeInscription demande = demandeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Demande d'inscription introuvable"));
        if (demande.getStatut() != StatutInscription.EN_ATTENTE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Cette demande a déjà été traitée");
        }
        return demande;
    }

    private static int compareDates(Instant a, Instant b) {
        if (a == null) return b == null ? 0 : 1;
        if (b == null) return -1;
        return a.compareTo(b);
    }

    private static DemandeInscriptionResponse toResponse(DemandeInscription demande) {
        return new DemandeInscriptionResponse(
                demande.getId(),
                demande.getNom(),
                demande.getPrenom(),
                demande.getEmail(),
                demande.getTelephone(),
                demande.getAdresseVerger(),
                demande.getDateDemande(),
                demande.getStatut(),
                demande.getMotifRefus(),
                demande.getTraiteParId(),
                demande.getUtilisateurId());
    }
}
