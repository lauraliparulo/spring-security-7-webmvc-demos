package de.demo.config;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.util.UUID;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration;
import org.springframework.security.config.annotation.web.configurers.oauth2.server.authorization.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.authorization.client.InMemoryRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;

/**
 * Spring Authorization Server configuration.
 *
 * <p>This bean declares a second {@link SecurityFilterChain} (order = 1) that handles
 * all OAuth2 / OIDC endpoints (e.g. {@code /oauth2/authorize}, {@code /oauth2/token},
 * {@code /.well-known/openid-configuration}). The existing application security chain
 * (order = 2, defined in {@link AppSecurityConfig}) handles the rest of the app.</p>
 *
 * <p>The authorization server is intentionally kept in-memory so the demo requires no
 * extra infrastructure. For production use, replace the in-memory stores with JPA-backed
 * implementations from {@code spring-authorization-server}.</p>
 */
@Configuration
public class AuthorizationServerConfig {

    /**
     * Authorization Server filter chain – order 1 so it takes priority over the
     * application chain.
     *
     * <ul>
     *   <li>Enables the default OAuth2 / OIDC endpoints.</li>
     *   <li>Redirects unauthenticated requests to the standard {@code /login} page.</li>
     *   <li>Enables OpenID Connect 1.0 support.</li>
     * </ul>
     */
    @Bean
    @Order(1)
    public SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http)
            throws Exception {

        OAuth2AuthorizationServerConfigurer authorizationServerConfigurer =
            new OAuth2AuthorizationServerConfigurer();
        RequestMatcher endpointsMatcher = authorizationServerConfigurer.getEndpointsMatcher();

        http
            // Scope this chain to the OAuth2/OIDC endpoints only, so it does not shadow
            // the application chain (AppSecurityConfig) which handles every other request.
            .securityMatcher(endpointsMatcher)
            .with(authorizationServerConfigurer, authorizationServer ->
                // Enable OpenID Connect 1.0 support
                authorizationServer.oidc(Customizer.withDefaults()))
            .authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
            // Redirect browser (text/html) requests to /login; non-browser clients
            // (e.g. the token endpoint) still get a 401 instead of a redirect.
            .exceptionHandling(exceptions -> exceptions
                .defaultAuthenticationEntryPointFor(
                    new LoginUrlAuthenticationEntryPoint("/login"),
                    new MediaTypeRequestMatcher(MediaType.TEXT_HTML)))
            // Accept access tokens for User Info and/or Client Registration
            .oauth2ResourceServer(rs -> rs.jwt(Customizer.withDefaults()));

        return http.build();
    }

    // -------------------------------------------------------------------------
    // Registered Clients
    // -------------------------------------------------------------------------

    /**
     * In-memory {@link RegisteredClientRepository} with two demo clients:
     *
     * <ol>
     *   <li><b>albums-client</b> – authorization_code + PKCE (the typical browser SPA /
     *       server-side web-app flow).</li>
     *   <li><b>service-client</b> – client_credentials (machine-to-machine / API flow).</li>
     * </ol>
     */
    @Bean
    public RegisteredClientRepository registeredClientRepository() {

        // --- 1. Browser / server-side web app client (auth code + PKCE) ---
        RegisteredClient albumsClient = RegisteredClient
            .withId(UUID.randomUUID().toString())
            .clientId("albums-client")
            // In Spring Security 7 / Boot 4 passwords must be encoded.
            // {noop} prefix disables encoding for the demo – use BCrypt in production.
            .clientSecret("{noop}albums-secret")
            .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
            // Redirect URI for the demo; replace with your actual client URI.
            .redirectUri("http://127.0.0.1:8080/login/oauth2/code/albums-client-oidc")
            .redirectUri("http://127.0.0.1:8080/authorized")
            .postLogoutRedirectUri("http://127.0.0.1:8080/")
            .scope(OidcScopes.OPENID)
            .scope(OidcScopes.PROFILE)
            .scope("albums.read")
            .scope("albums.write")
            .clientSettings(ClientSettings.builder()
                // PKCE is required for public clients and recommended for confidential ones
                .requireProofKey(true)
                // Show the consent screen so users can review requested scopes
                .requireAuthorizationConsent(true)
                .build())
            .tokenSettings(TokenSettings.builder()
                .accessTokenTimeToLive(Duration.ofMinutes(30))
                .refreshTokenTimeToLive(Duration.ofDays(1))
                .build())
            .build();

        // --- 2. Machine-to-machine / service client (client_credentials) ---
        RegisteredClient serviceClient = RegisteredClient
            .withId(UUID.randomUUID().toString())
            .clientId("service-client")
            .clientSecret("{noop}service-secret")
            // Accept the client secret either via HTTP Basic or as POST body params.
            .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
            .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
            .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
            .scope("albums.read")
            .tokenSettings(TokenSettings.builder()
                .accessTokenTimeToLive(Duration.ofHours(1))
                .build())
            .build();

        return new InMemoryRegisteredClientRepository(albumsClient, serviceClient);
    }

    // -------------------------------------------------------------------------
    // JWK / JWT support
    // -------------------------------------------------------------------------

    /**
     * Generates an in-memory RSA key pair at startup for signing JWTs.
     * In production, load the key from a key store or secrets manager so that
     * tokens remain valid across restarts and deployments.
     */
    @Bean
    public JWKSource<SecurityContext> jwkSource() {
        KeyPair keyPair = generateRsaKeyPair();
        RSAPublicKey  publicKey  = (RSAPublicKey)  keyPair.getPublic();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();

        RSAKey rsaKey = new RSAKey.Builder(publicKey)
            .privateKey(privateKey)
            .keyID(UUID.randomUUID().toString())
            .build();

        return new ImmutableJWKSet<>(new JWKSet(rsaKey));
    }

    /** Decodes / verifies JWTs issued by this authorization server. */
    @Bean
    public JwtDecoder jwtDecoder(JWKSource<SecurityContext> jwkSource) {
        return OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource);
    }

    /** Central settings bean – issuer URI and all default endpoint paths. */
    @Bean
    public AuthorizationServerSettings authorizationServerSettings() {
        return AuthorizationServerSettings.builder()
            .issuer("http://localhost:8080")
            .build();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static KeyPair generateRsaKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Failed to generate RSA key pair", ex);
        }
    }
}
