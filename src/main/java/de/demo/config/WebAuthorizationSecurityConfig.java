package de.demo.config;

import static org.springframework.security.config.Customizer.withDefaults;

import java.util.Arrays;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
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

@Configuration
@EnableMethodSecurity
@EnableWebSecurity
public class WebAuthorizationSecurityConfig {

	@Autowired
	private CustomAuthenticationSuccessHandler authenticationSuccessHandler;

	@Autowired
	private CustomAuthenticationFailureHandler authenticationFailureHandler;
	
	
	@Bean
	public AccessDeniedHandler accessDeniedHandler() {
	   return new CustomAccessDeniedHandler();
	}
	
	 
	@Bean(name = "securityFilterChain")
	SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {



		httpSecurity
	        // ✅ CSRF
	        .csrf(csrf -> csrf
	            .ignoringRequestMatchers("/h2-console/**")
	        )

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

	        // ✅ Form Login
	        .formLogin(form -> form
	            .successHandler(authenticationSuccessHandler)
	            .failureHandler(authenticationFailureHandler)
	        )

	        // ✅ Exception Handling
	        .exceptionHandling(ex -> ex
	            .accessDeniedHandler(accessDeniedHandler())
	        )

	        // ✅ Filters
	        .addFilterAfter(new AuthenticationLoggingFilter(), BasicAuthenticationFilter.class)
	        .addFilterAfter(new CsrfTokenLogger(), CsrfFilter.class)
	        // .addFilterBefore(new RequestValidationFilter(), BasicAuthenticationFilter.class)

	        // ✅ Authorization
	        .authorizeHttpRequests(auth -> auth

	            // Public
	            .requestMatchers("/login", "/logout").permitAll()

	            // Admin
	            .requestMatchers("/admin", "/actuator/**").hasRole("ADMIN")
	            .requestMatchers("/h2-console/**").hasRole("ADMIN")

	            // Authenticated endpoints
	            .requestMatchers(HttpMethod.POST, "/search").authenticated()
	            .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
	            .requestMatchers(HttpMethod.POST, "/delete/**", "/new-video").authenticated()

	            // Misc
	            .requestMatchers("/accessdenied", "/loginerror").authenticated()

	            // Default
	            .anyRequest().authenticated()
	        );

	    return httpSecurity.build();

	}
	
	@Bean
	CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(Arrays.asList("https://example.com"));
		configuration.setAllowedMethods(Arrays.asList("GET","POST"));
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

	

