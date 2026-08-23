package de.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Standard application security configuration.
 *
 * <p>This filter chain (order = 2) handles the application's own endpoints –
 * the album management UI and H2 console. It is distinct from the authorization
 * server chain in {@link AuthorizationServerConfig}.</p>
 *
 * <p>Users are stored in memory for demo purposes. Replace
 * {@link InMemoryUserDetailsManager} with a JPA-backed service in production.</p>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class AppSecurityConfig {

    /**
     * Application filter chain – runs after the auth-server chain (order 2).
     *
     * <ul>
     *   <li>H2 console is accessible without authentication (demo only).</li>
     *   <li>All other requests require a logged-in user.</li>
     *   <li>Default form login is enabled.</li>
     * </ul>
     */
    @Bean
    @Order(2)
    public SecurityFilterChain appSecurityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Allow H2 console and static assets without login (demo convenience)
                .requestMatchers("/h2-console/**", "/actuator/health").permitAll()
                // Everything else needs an authenticated user
                .anyRequest().authenticated()
            )
            .formLogin(Customizer.withDefaults())
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
            )
            // Disable CSRF for H2 console frames (demo only)
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/h2-console/**")
            )
            // Allow H2 console to use frames (demo only)
            .headers(headers -> headers
                .frameOptions(frame -> frame.sameOrigin())
            );

        return http.build();
    }

    // -------------------------------------------------------------------------
    // In-memory users
    // -------------------------------------------------------------------------

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        UserDetails alice = User.builder()
            .username("alice")
            .password(encoder.encode("password"))
            .roles("USER")
            .build();

        UserDetails admin = User.builder()
            .username("admin")
            .password(encoder.encode("admin"))
            .roles("USER", "ADMIN")
            .build();

        return new InMemoryUserDetailsManager(alice, admin);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
