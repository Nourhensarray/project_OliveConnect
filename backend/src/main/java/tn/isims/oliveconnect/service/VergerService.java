package tn.isims.oliveconnect.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.isims.oliveconnect.dto.CreateVergerRequest;
import tn.isims.oliveconnect.dto.VergerResponse;
import tn.isims.oliveconnect.entity.GeoPoint;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.User;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.entity.VergerStatut;
import tn.isims.oliveconnect.repository.UserRepository;
import tn.isims.oliveconnect.repository.VergerRepository;
import tn.isims.oliveconnect.security.CustomUserDetails;

@Service
public class VergerService {

    private static final Set<String> VALID_MATURITY = Set.of(
            "NON_MUR", "MATURE", "EN_RECOLTE", "RECOLTE"
    );

    private final VergerRepository vergerRepository;
    private final UserRepository userRepository;

    public VergerService(VergerRepository vergerRepository, UserRepository userRepository) {
        this.vergerRepository = vergerRepository;
        this.userRepository = userRepository;
    }

    public List<VergerResponse> getAccessibleVergers(CustomUserDetails userDetails) {
        List<String> droits = userDetails.getDroits();
        List<Verger> vergers;

        if (droits.contains("CONSULTER_TOUS_VERGERS")) {
            vergers = vergerRepository.findAll();
        } else if (droits.contains("CONSULTER_SES_VERGERS")) {
            vergers = vergerRepository.findByAgriculteurId(userDetails.getUser().getId());
        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous n'avez pas les droits nécessaires pour consulter les vergers"
            );
        }

        Map<String, String> ownerNames = userRepository.findAll().stream()
                .collect(Collectors.toMap(
                        User::getId,
                        u -> u.getPrenom() + " " + u.getNom(),
                        (a, b) -> a
                ));

        return vergers.stream()
                .map(v -> toResponse(v, ownerNames.getOrDefault(v.getAgriculteurId(), "Non assigné")))
                .toList();
    }

    public VergerResponse createVerger(CreateVergerRequest request, CustomUserDetails userDetails) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (vergerRepository.existsByCode(code)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Un verger avec ce code existe déjà : " + code);
        }

        String ownerId;
        String ownerName;
        User caller = userDetails.getUser();
        boolean isAdmin = caller.getRole() == Role.ADMINISTRATEUR;

        if (isAdmin && request.agriculteurId() != null && !request.agriculteurId().isBlank()) {
            User owner = userRepository.findById(request.agriculteurId().trim())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Agriculteur introuvable"));
            if (owner.getRole() != Role.AGRICULTEUR) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Le propriétaire d'un verger doit avoir le rôle Agriculteur");
            }
            ownerId = owner.getId();
            ownerName = owner.getPrenom() + " " + owner.getNom();
        } else if (caller.getRole() == Role.AGRICULTEUR) {
            ownerId = caller.getId();
            ownerName = caller.getPrenom() + " " + caller.getNom();
        } else {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Veuillez sélectionner un agriculteur propriétaire");
        }

        String maturite = request.statutMaturite() != null
                && VALID_MATURITY.contains(request.statutMaturite().trim().toUpperCase(Locale.ROOT))
                ? request.statutMaturite().trim().toUpperCase(Locale.ROOT)
                : "NON_MUR";

        double lon = request.longitude() != null ? request.longitude() : 10.7600;
        double lat = request.latitude() != null ? request.latitude() : 34.7406;

        Verger verger = new Verger(
                code,
                request.nom().trim(),
                true,
                ownerId,
                UserMapper.trimToNull(request.region()),
                request.superficie(),
                request.nbArbres(),
                UserMapper.trimToNull(request.varietePrincipale()),
                new VergerStatut(maturite, "INITIAL", "2026-2027", Instant.now()),
                new GeoPoint(lon, lat),
                List.of()
        );

        Verger saved = vergerRepository.save(verger);
        return toResponse(saved, ownerName);
    }

    private VergerResponse toResponse(Verger v, String ownerName) {
        String maturite = v.getStatut() != null ? v.getStatut().getValeur() : "NON_MUR";
        String variete = v.getVarietePrincipale();
        if ((variete == null || variete.isBlank()) && v.getParcelles() != null && !v.getParcelles().isEmpty()) {
            variete = v.getParcelles().get(0).getVariete() != null
                    ? v.getParcelles().get(0).getVariete().getNom()
                    : null;
        }
        return new VergerResponse(
                v.getId(),
                v.getCode(),
                v.getNom(),
                v.isActif(),
                v.getAgriculteurId(),
                ownerName,
                v.getRegion() != null ? v.getRegion() : "Non renseignée",
                v.getSuperficie(),
                v.getNbArbres(),
                variete != null ? variete : "Non renseignée",
                maturite
        );
    }
}
