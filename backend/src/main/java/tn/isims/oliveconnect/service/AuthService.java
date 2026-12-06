package tn.isims.oliveconnect.service;

import java.util.List;
import java.util.Locale;

import com.mongodb.MongoException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.isims.oliveconnect.dto.AuthResponse;
import tn.isims.oliveconnect.dto.ChangePasswordRequest;
import tn.isims.oliveconnect.dto.LoginRequest;
import tn.isims.oliveconnect.dto.UpdateOwnProfileRequest;
import tn.isims.oliveconnect.dto.UserResponse;
import tn.isims.oliveconnect.entity.RoleConfig;
import tn.isims.oliveconnect.entity.User;
import tn.isims.oliveconnect.repository.RoleConfigRepository;
import tn.isims.oliveconnect.repository.UserRepository;
import tn.isims.oliveconnect.security.CustomUserDetails;
import tn.isims.oliveconnect.security.JwtService;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleConfigRepository roleConfigRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            RoleConfigRepository roleConfigRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.roleConfigRepository = roleConfigRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.password())
            );
        } catch (DisabledException ex) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Votre compte est désactivé. Contactez un administrateur.");
        } catch (BadCredentialsException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect");
        } catch (AuthenticationServiceException ex) {
            if (isDatabaseError(ex)) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Base de données MongoDB indisponible ou erreur de connexion.",
                        ex);
            }
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Erreur interne lors de l'authentification.",
                    ex);
        }

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        User user = userDetails.getUser();
        List<String> droits = userDetails.getDroits();

        String roleLibelle = roleConfigRepository.findById(user.getRole().name())
                .map(RoleConfig::getLibelle)
                .orElseGet(() -> user.getRole().getLibelle());

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, "Bearer", UserMapper.toResponse(user, roleLibelle), droits);
    }

    public AuthResponse getCurrentUser(CustomUserDetails userDetails) {
        User user = userDetails.getUser();
        String roleLibelle = roleConfigRepository.findById(user.getRole().name())
                .map(RoleConfig::getLibelle)
                .orElseGet(() -> user.getRole().getLibelle());

        return new AuthResponse(
                null,
                "Bearer",
                UserMapper.toResponse(user, roleLibelle),
                userDetails.getDroits()
        );
    }

    public void changePassword(CustomUserDetails userDetails, ChangePasswordRequest request) {
        User user = userDetails.getUser();

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le mot de passe actuel est incorrect");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    public UserResponse updateProfile(CustomUserDetails userDetails, UpdateOwnProfileRequest request) {
        User user = userRepository.findById(userDetails.getUser().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailAndIdNot(email, user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet email est déjà utilisé par un autre compte");
        }
        user.setNom(request.nom().trim());
        user.setPrenom(request.prenom().trim());
        user.setEmail(email);
        user.setTelephone(UserMapper.trimToNull(request.telephone()));
        User saved = userRepository.save(user);
        String roleLibelle = roleConfigRepository.findById(saved.getRole().name())
                .map(RoleConfig::getLibelle).orElseGet(saved.getRole()::getLibelle);
        return UserMapper.toResponse(saved, roleLibelle);
    }

    private static boolean isDatabaseError(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof DataAccessException || current instanceof MongoException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
