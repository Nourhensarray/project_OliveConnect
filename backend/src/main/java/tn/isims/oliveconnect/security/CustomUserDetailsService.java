package tn.isims.oliveconnect.security;

import java.util.List;
import java.util.Locale;

import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import tn.isims.oliveconnect.entity.RoleConfig;
import tn.isims.oliveconnect.entity.User;
import tn.isims.oliveconnect.repository.RoleConfigRepository;
import tn.isims.oliveconnect.repository.UserRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final RoleConfigRepository roleConfigRepository;

    public CustomUserDetailsService(
            UserRepository userRepository,
            RoleConfigRepository roleConfigRepository) {
        this.userRepository = userRepository;
        this.roleConfigRepository = roleConfigRepository;
    }

    @Override
    public CustomUserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable : " + normalizedEmail));

        List<String> droits = roleConfigRepository.findById(user.getRole().name())
                .map(RoleConfig::getDroits)
                .orElseGet(() -> user.getRole().getDefaultDroits());
        if (!user.getRole().canAccessDashboard()) {
            droits = droits.stream()
                    .filter(droit -> !"CONSULTER_TABLEAU_BORD".equals(droit))
                    .toList();
        }

        return new CustomUserDetails(user, droits);
    }
}
