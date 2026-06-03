package de.demo.config;

import java.util.Arrays;

import org.springframework.beans.factory.annotation.Autowired;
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
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import de.demo.filters.AuthenticationLoggingFilter;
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

    @Autowired
    private CustomAuthenticationSuccessHandler authenticationSuccessHandler;

    @Autowired
    private CustomAuthenticationFailureHandler authenticationFailureHandler;

    @Autowired
    private CustomOneTimeTokenGenerationSuccessHandler oneTimeTokenGenerationSuccessHandler;

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return new CustomAccessDeniedHandler();
    }

		@Bean
	AuthorizationManager<Object> authmanager() {
		return AuthorizationManagerFactories.multiFactor()
			.requireFactor((f) -> f.passwordAuthority())
			.requireFactor((f) -> f.ottAuthority())
			.build()
			.authenticated();
	}

    @Bean(name = "securityFilterChain")
    SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {

        httpSecurity
                // ✅ CSRF
                .csrf(csrf -> csrf
                .ignoringRequestMatchers("/h2-console/**").ignoringRequestMatchers("/login/ott", "/ott/generate"))
                
                // ✅ CORS
                .cors(Customizer.withDefaults())
                // ✅ HTTP Basic
                .httpBasic(Customizer.withDefaults())
                /*
	        .httpBasic(config -> config
	            .realmName("OTHER")
	            .authenticationEntryPoint(customAuthenticationEntryPoint())
	        )
                 */
                .authorizeHttpRequests(auth -> auth
                // .requestMatchers("/admin/**").hasAllAuthorities(
                // 	"ROLE_ADMIN",
                // 	FactorGrantedAuthority.PASSWORD_AUTHORITY,
                // 	FactorGrantedAuthority.OTT_AUTHORITY
                // )

                // Public

                .requestMatchers(
                        "/login/**", "/otp/**", "/ott/**",
                        "/logout",
                        "/accessdenied",
                        "/register",
                        "/qr"
                ).permitAll()
                // Admin


                .requestMatchers("/admin", "/actuator/**").hasRole("ADMIN")
                .requestMatchers("/h2-console/**").hasRole("ADMIN")
                // Authenticated endpoints
                .requestMatchers(HttpMethod.POST, "/search").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/delete/**", "/new-video").authenticated()
                // Misc
                //   .requestMatchers("/accessdenied", "/loginerror").authenticated()
                 //.requestMatchers("/login/otp").hasAuthority(FactorGrantedAuthority.PASSWORD_AUTHORITY)
                // Default
                .anyRequest().hasAuthority(FactorGrantedAuthority.PASSWORD_AUTHORITY)
                )
                // 			.formLogin(Customizer.withDefaults())
                // .oneTimeTokenLogin(Customizer.withDefaults())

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
                // ✅ Exception Handling
                .exceptionHandling(ex -> ex
                .accessDeniedHandler(accessDeniedHandler())
                )
                // ✅ Filters
                .addFilterAfter(new AuthenticationLoggingFilter(), BasicAuthenticationFilter.class)
				
.addFilterBefore(new de.demo.filters.OttDebugFilter(),
                 BasicAuthenticationFilter.class)

                .addFilterAfter(new CsrfTokenLogger(), CsrfFilter.class);
        // .addFilterBefore(new RequestValidationFilter(), BasicAuthenticationFilter.class)

        // ✅ Authorization
        return httpSecurity.build();

    }

    
@Bean
public OneTimeTokenService oneTimeTokenService() {
    return new CustomOneTimeTokenService();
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

}
