package tn.isims.oliveconnect.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tn.isims.oliveconnect.security.JwtAuthenticationFilter;
import tn.isims.oliveconnect.security.RestAccessDeniedHandler;
import tn.isims.oliveconnect.security.RestAuthenticationEntryPoint;

@Configuration
@EnableMethodSecurity
public class F1F3SecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain f1F3SecurityFilterChain(
            HttpSecurity http,
            ObjectProvider<JwtAuthenticationFilter> jwtFilterProvider,
            ObjectProvider<RestAuthenticationEntryPoint> entryPointProvider,
            ObjectProvider<RestAccessDeniedHandler> accessDeniedProvider) throws Exception {
        RestAuthenticationEntryPoint entryPoint = entryPointProvider.getIfAvailable();
        RestAccessDeniedHandler accessDeniedHandler = accessDeniedProvider.getIfAvailable();

        http
                .securityMatcher(
                        "/api/demandes-recolte/**",
                        "/api/vergers/**",
                        "/api/varietes/**",
                        "/api/collectes/**",
                        "/api/ressources/**",
                        "/api/tournees/**",
                        "/api/pressoirs/**",
                        "/api/notifications/**",
                        "/api/alertes/**"
                )
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> {
                    if (entryPoint != null) {
                        ex.authenticationEntryPoint(entryPoint);
                    } else {
                        ex.authenticationEntryPoint((request, response, authException) ->
                                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Authentification requise"));
                    }
                    if (accessDeniedHandler != null) {
                        ex.accessDeniedHandler(accessDeniedHandler);
                    }
                })
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/vergers/carte/publique").permitAll()
                        .anyRequest().authenticated());

        JwtAuthenticationFilter jwtFilter = jwtFilterProvider.getIfAvailable();
        if (jwtFilter != null) {
            http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        }
        return http.build();
    }
}
