package tn.isims.oliveconnect.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.bson.types.ObjectId;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.isims.oliveconnect.dto.RegisterRequest;
import tn.isims.oliveconnect.dto.UpdateUserRequest;
import tn.isims.oliveconnect.dto.UserResponse;
import tn.isims.oliveconnect.entity.Adhesion;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.RoleConfig;
import tn.isims.oliveconnect.entity.User;
import tn.isims.oliveconnect.repository.RoleConfigRepository;
import tn.isims.oliveconnect.repository.PressoirRepository;
import tn.isims.oliveconnect.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleConfigRepository roleConfigRepository;
    private final PasswordEncoder passwordEncoder;
    private final PressoirRepository pressoirRepository;

    public UserService(
            UserRepository userRepository,
            RoleConfigRepository roleConfigRepository,
            PasswordEncoder passwordEncoder,
            PressoirRepository pressoirRepository) {
        this.userRepository = userRepository;
        this.roleConfigRepository = roleConfigRepository;
        this.passwordEncoder = passwordEncoder;
        this.pressoirRepository = pressoirRepository;
    }

    public UserResponse create(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Cet email est déjà utilisé"
            );
        }

        Adhesion adhesion = UserMapper.buildAdhesion(
                request.role(), request.numeroAdherent(), request.adresse(), null);

        if (adhesion != null && userRepository.existsByAdhesionNumeroAdherent(adhesion.getNumeroAdherent())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Ce numéro d'adhérent est déjà utilisé"
            );
        }

        User user = new User();
        user.setNom(request.nom().trim());
        user.setPrenom(request.prenom().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setTelephone(UserMapper.trimToNull(request.telephone()));
        user.setRole(request.role());
        user.setActif(true);
        user.setDateCreation(Instant.now());
        user.setAdhesion(adhesion);
        user.setPressoirId(resolvePressoirId(request.role(), request.pressoirId()));

        User saved = userRepository.save(user);
        return UserMapper.toResponse(saved, resolveRoleLibelle(saved.getRole()));
    }

    public List<UserResponse> getAll(Role roleFilter, Boolean actifFilter, String search) {
        String query = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        Map<String, String> roleLabels = roleConfigRepository.findAll().stream()
                .collect(Collectors.toMap(RoleConfig::getNom, RoleConfig::getLibelle, (a, b) -> a));

        return userRepository.findAll()
                .stream()
                .filter(u -> roleFilter == null || u.getRole() == roleFilter)
                .filter(u -> actifFilter == null || u.isActif() == actifFilter)
                .filter(u -> query.isEmpty()
                        || u.getNom().toLowerCase(Locale.ROOT).contains(query)
                        || u.getPrenom().toLowerCase(Locale.ROOT).contains(query)
                        || u.getEmail().toLowerCase(Locale.ROOT).contains(query))
                .map(u -> UserMapper.toResponse(
                        u,
                        roleLabels.getOrDefault(u.getRole().name(), u.getRole().getLibelle())))
                .toList();
    }

    public UserResponse getById(String id) {
        User user = findUser(id);
        return UserMapper.toResponse(user, resolveRoleLibelle(user.getRole()));
    }

    public UserResponse update(String id, UpdateUserRequest request, String currentUserEmail) {
        User user = findUser(id);

        if (request.email() != null && !request.email().isBlank()) {
            String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
            if (userRepository.existsByEmailAndIdNot(normalizedEmail, id)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Cet email est déjà utilisé par un autre compte"
                );
            }
            user.setEmail(normalizedEmail);
        }

        if (user.getEmail().equalsIgnoreCase(currentUserEmail) && request.role() != Role.ADMINISTRATEUR) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vous ne pouvez pas retirer votre propre rôle Administrateur"
            );
        }

        Adhesion adhesion = UserMapper.buildAdhesion(
                request.role(), request.numeroAdherent(), request.adresse(), user.getAdhesion());
        if (adhesion != null && userRepository.existsByAdhesionNumeroAdherentAndIdNot(
                adhesion.getNumeroAdherent(), id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Ce numéro d'adhérent est déjà utilisé par un autre compte"
            );
        }

        user.setNom(request.nom().trim());
        user.setPrenom(request.prenom().trim());
        user.setTelephone(UserMapper.trimToNull(request.telephone()));
        user.setRole(request.role());
        user.setAdhesion(adhesion);
        user.setPressoirId(resolvePressoirId(request.role(), request.pressoirId()));

        User saved = userRepository.save(user);
        return UserMapper.toResponse(saved, resolveRoleLibelle(saved.getRole()));
    }

    public UserResponse updateRole(String id, Role newRole, String currentUserEmail) {
        User user = findUser(id);

        if (user.getEmail().equalsIgnoreCase(currentUserEmail) && newRole != Role.ADMINISTRATEUR) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vous ne pouvez pas retirer votre propre rôle Administrateur"
            );
        }

        if (newRole == Role.RESPONSABLE_PRESSOIR && user.getPressoirId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Modifiez le compte pour lui affecter un pressoir avant de changer son rôle");
        }
        user.setRole(newRole);
        user.setAdhesion(UserMapper.buildAdhesion(newRole, null, null, user.getAdhesion()));

        User saved = userRepository.save(user);
        return UserMapper.toResponse(saved, resolveRoleLibelle(saved.getRole()));
    }

    public void deactivate(String id, String currentUserEmail) {
        User user = findUser(id);

        if (user.getEmail().equalsIgnoreCase(currentUserEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vous ne pouvez pas désactiver votre propre compte"
            );
        }

        user.setActif(false);
        userRepository.save(user);
    }

    public void activate(String id) {
        User user = findUser(id);
        user.setActif(true);
        userRepository.save(user);
    }

    public void resetPassword(String id, String newPassword) {
        User user = findUser(id);
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    private User findUser(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Utilisateur introuvable"
                ));
    }

    private String resolveRoleLibelle(Role role) {
        return roleConfigRepository.findById(role.name())
                .map(RoleConfig::getLibelle)
                .orElseGet(role::getLibelle);
    }

    private ObjectId resolvePressoirId(Role role, String rawId) {
        if (role != Role.RESPONSABLE_PRESSOIR) return null;
        if (rawId == null || !ObjectId.isValid(rawId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Un pressoir valide doit être affecté au responsable");
        }
        ObjectId id = new ObjectId(rawId);
        if (!pressoirRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pressoir introuvable");
        }
        return id;
    }
}
