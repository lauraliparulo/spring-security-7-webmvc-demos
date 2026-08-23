package de.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * OAuth2 Resource Server configuration.
 *
 * <p>Exposes {@code /api/**} as a protected API that accepts JWT Bearer tokens
 * issued by this application's embedded Authorization Server.  Clients must
 * obtain an access token first (e.g. via the {@code client_credentials} flow)
 * and include it as {@code Authorization: Bearer <token>} on every API call.</p>
 *
 * <p>This is a <em>third</em> filter chain (order = 0 – highest priority) so it
 * intercepts {@code /api/**} requests before the auth-server and form-login chains.</p>
 */
@Configuration
public class ResourceServerConfig {

    @Bean
    @Order(0)
    public SecurityFilterChain resourceServerSecurityFilterChain(HttpSecurity http)
            throws Exception {
        http
            .securityMatcher("/api/**")
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/api/albums/**").hasAuthority("SCOPE_albums.read")
                .requestMatchers(HttpMethod.POST, "/api/albums/**").hasAuthority("SCOPE_albums.write")
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(rs -> rs.jwt(Customizer.withDefaults()));

        return http.build();
    }
}
