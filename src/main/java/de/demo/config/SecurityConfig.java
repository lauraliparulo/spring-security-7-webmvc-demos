package de.demo.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.ott.OneTimeTokenService;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagerFactories;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authorization.EnableMultiFactorAuthentication;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import de.demo.filters.CsrfTokenLogger;
import de.demo.handlers.CustomAccessDeniedHandler;
import de.demo.handlers.CustomAuthenticationFailureHandler;
import de.demo.handlers.CustomAuthenticationSuccessHandler;
import de.demo.handlers.CustomOneTimeTokenGenerationSuccessHandler;
import de.demo.service.CustomOneTimeTokenService;

@Configuration
@EnableMethodSecurity
@EnableWebSecurity
@EnableMultiFactorAuthentication(
        authorities = {
            FactorGrantedAuthority.PASSWORD_AUTHORITY,
            FactorGrantedAuthority.OTT_AUTHORITY
        }
)
public class SecurityConfig {

    private final CustomAuthenticationSuccessHandler authenticationSuccessHandler;
    private final CustomAuthenticationFailureHandler authenticationFailureHandler;
    private final CustomOneTimeTokenGenerationSuccessHandler oneTimeTokenGenerationSuccessHandler;

    SecurityConfig(CustomAuthenticationSuccessHandler authenticationSuccessHandler,
            CustomAuthenticationFailureHandler authenticationFailureHandler,
            CustomOneTimeTokenGenerationSuccessHandler oneTimeTokenGenerationSuccessHandler) {
        this.authenticationSuccessHandler = authenticationSuccessHandler;
        this.authenticationFailureHandler = authenticationFailureHandler;
        this.oneTimeTokenGenerationSuccessHandler = oneTimeTokenGenerationSuccessHandler;
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return new CustomAccessDeniedHandler();
    }

        @Bean
        AuthorizationManager<Object> authmanager() {
                return AuthorizationManagerFactories.multiFactor()
                                .requireFactor(factor -> factor.passwordAuthority())
                                .requireFactor(factor -> factor.ottAuthority())
                                .build()
                                .authenticated();
        }

    @Bean(name = "securityFilterChain")
    SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {

        httpSecurity
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/h2-console/**", "/login/ott", "/ott/generate"))
                .cors(Customizer.withDefaults())
                .httpBasic(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login/**", "/otp/**", "/ott/**", "/logout", "/accessdenied", "/register", "/qr")
                        .permitAll()
                        .requestMatchers("/admin", "/actuator/**", "/h2-console/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/search").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/delete/**", "/new-album").authenticated()
                        .anyRequest().hasAuthority(FactorGrantedAuthority.PASSWORD_AUTHORITY)
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler(authenticationSuccessHandler)
                        .failureHandler(authenticationFailureHandler)
                        .permitAll()
                )
                .oneTimeTokenLogin(ott -> ott
                        .loginPage("/otp")
                        .tokenGenerationSuccessHandler(oneTimeTokenGenerationSuccessHandler)
                )
                .exceptionHandling(ex -> ex
                    .accessDeniedHandler(accessDeniedHandler()))
                .addFilterAfter(new CsrfTokenLogger(), CsrfFilter.class);
        return httpSecurity.build();
    }

    @Bean
    public OneTimeTokenService oneTimeTokenService() {
        return new CustomOneTimeTokenService();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("http://localhost:8080"));
        configuration.setAllowedMethods(List.of("GET", "POST"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
