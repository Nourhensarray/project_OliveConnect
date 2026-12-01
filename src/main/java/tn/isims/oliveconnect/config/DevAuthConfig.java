package tn.isims.oliveconnect.config;

import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("dev")
@RequiredArgsConstructor
public class DevAuthConfig {

    private static final String COLLECTION_UTILISATEURS = "utilisateurs";
    private static final String COLLECTION_USERS_FALLBACK = "users";

    private final MongoTemplate mongoTemplate;

    @Bean
    public PasswordEncoder devPasswordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public UserDetailsService devUserDetailsService() {
        return username -> {
            Document doc = findUserByEmail(username);
            if (doc == null) {
                throw new UsernameNotFoundException("Utilisateur introuvable : " + username);
            }
            String email = doc.getString("email");
            String rawPassword = doc.getString("motDePasse");
            if (rawPassword == null) {
                rawPassword = doc.getString("password");
            }
            if (rawPassword == null) {
                throw new UsernameNotFoundException("Mot de passe absent pour : " + username);
            }
            String encodedPassword = normalizeDelegatingPassword(rawPassword);
            String role = doc.getString("role");
            boolean actif = !Boolean.FALSE.equals(doc.getBoolean("actif"));

            return User.withUsername(email)
                    .password(encodedPassword)
                    .roles(role)
                    .disabled(!actif)
                    .build();
        };
    }

    private Document findUserByEmail(String email) {
        Query query = Query.query(Criteria.where("email").is(email));
        Document doc = mongoTemplate.findOne(query, Document.class, COLLECTION_UTILISATEURS);
        if (doc != null) {
            return doc;
        }
        return mongoTemplate.findOne(query, Document.class, COLLECTION_USERS_FALLBACK);
    }

    private String normalizeDelegatingPassword(String rawPassword) {
        if (rawPassword.startsWith("{")) {
            return rawPassword;
        }
        if (rawPassword.startsWith("$2a$") || rawPassword.startsWith("$2b$") || rawPassword.startsWith("$2y$")) {
            return "{bcrypt}" + rawPassword;
        }
        return "{noop}" + rawPassword;
    }
}
