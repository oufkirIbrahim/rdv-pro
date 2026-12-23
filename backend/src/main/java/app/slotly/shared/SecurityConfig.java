package app.slotly.shared;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Sécurité provisoire : un seul compte, en HTTP Basic (voir application.yaml).
 * Keycloak et les JWT la remplaceront en phase 2, avec le filtrage par établissement.
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health").permitAll()
                        // La doc est lisible sans compte ; les appels à /api restent protégés.
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                // Pas de session ni de formulaire HTML : chaque requête porte ses identifiants.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Sans cette ligne, tous les POST / PUT / DELETE sans jeton CSRF répondent 403.
                .csrf(csrf -> csrf.disable())
                .build();
    }
}
