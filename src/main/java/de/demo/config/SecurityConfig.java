package de.demo.config;

import java.security.cert.X509Certificate;
import java.util.Arrays;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authorization.EnableMultiFactorAuthentication;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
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

@Configuration
@EnableMethodSecurity
@EnableWebSecurity
@EnableMultiFactorAuthentication(
        authorities = {
            FactorGrantedAuthority.X509_AUTHORITY,
            FactorGrantedAuthority.PASSWORD_AUTHORITY
        }
)
public class SecurityConfig {

    private final CustomAuthenticationSuccessHandler authenticationSuccessHandler;
    private final CustomAuthenticationFailureHandler authenticationFailureHandler;
    private final UserDetailsService userDetailsService;

    SecurityConfig(CustomAuthenticationSuccessHandler authenticationSuccessHandler,
            CustomAuthenticationFailureHandler authenticationFailureHandler,
            UserDetailsService userDetailsService) {
        this.authenticationSuccessHandler = authenticationSuccessHandler;
        this.authenticationFailureHandler = authenticationFailureHandler;
        this.userDetailsService = userDetailsService;
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return new CustomAccessDeniedHandler();
    }

    @Bean(name = "securityFilterChain")
    SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {


        httpSecurity
                //X509
                .x509(x509 -> x509.x509PrincipalExtractor(SecurityConfig::extractCn)
            .   userDetailsService(userDetailsService))
                // ✅ CSRF
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
                // ✅ CORS
                .cors(Customizer.withDefaults())
                // ✅ HTTP Basic
                .httpBasic(Customizer.withDefaults())

                .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                        "/login/**",
                        "/logout",
                    "/accessdenied"
                ).permitAll()
                // Admin


                .requestMatchers("/admin", "/actuator/**").hasRole("ADMIN")
                .requestMatchers("/h2-console/**").hasRole("ADMIN")
                // Authenticated endpoints
                .requestMatchers(HttpMethod.POST, "/search").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/delete/**", "/new-album").authenticated()
                // MFA (X509 + Password) is enforced by the DefaultAuthorizationManagerFactory
                // registered via @EnableMultiFactorAuthentication.
                .anyRequest().authenticated()
                )
                .formLogin(form -> form
                .loginPage("/login")
                .successHandler(authenticationSuccessHandler)

                .failureHandler(authenticationFailureHandler)
                .permitAll()
                )
                // ✅ Exception Handling
                .exceptionHandling(ex -> ex
                .accessDeniedHandler(accessDeniedHandler())
                )
                .addFilterAfter(new CsrfTokenLogger(), CsrfFilter.class);

        // ✅ Authorization
        return httpSecurity.build();

    }
    @Bean
    CorsConfigurationSource corsConfigurationSource() {

		
  CorsConfiguration configuration = new CorsConfiguration();
    
    configuration.setAllowedOrigins(Arrays.asList("http://localhost:8080")); // ✅ match your app
    configuration.setAllowedMethods(Arrays.asList("GET","POST"));
    configuration.setAllowCredentials(true); // ✅ IMPORTANT!

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
    }
//	
//	@Bean
//    public AccessDeniedHandler accessDenied() {
//        return new CustomAccessDeniedExceptionHandler();
//    }


    static String extractCn(X509Certificate cert) {

    String dn = cert.getSubjectX500Principal().getName();

    return Arrays.stream(dn.split(","))
            .map(String::trim)
            .filter(part -> part.startsWith("CN="))
            .map(part -> part.substring(3))
            .findFirst()
            .orElseThrow(() ->
                new BadCredentialsException("No CN found in certificate")
            );
}


}
