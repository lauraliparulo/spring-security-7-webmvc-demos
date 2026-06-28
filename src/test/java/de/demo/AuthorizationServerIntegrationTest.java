package de.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Smoke tests for the Authorization Server endpoints and the protected API.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationServerIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    // ── Authorization Server discovery ────────────────────────────────────────

    @Test
    void oidcDiscoveryEndpoint_shouldReturnIssuerAndEndpoints() throws Exception {
        mockMvc.perform(get("/.well-known/openid-configuration"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.issuer").value("http://localhost:9000"))
            .andExpect(jsonPath("$.token_endpoint").exists())
            .andExpect(jsonPath("$.jwks_uri").exists());
    }

    @Test
    void jwksEndpoint_shouldReturnPublicKey() throws Exception {
        mockMvc.perform(get("/oauth2/jwks"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.keys").isArray());
    }

    // ── Resource Server protection ────────────────────────────────────────────

    @Test
    void albumsApi_withoutToken_shouldReturn401() throws Exception {
        mockMvc.perform(get("/api/albums"))
            .andExpect(status().isUnauthorized());
    }

    // ── Application (form-login) chain ────────────────────────────────────────

    @Test
    void homePage_whenNotLoggedIn_shouldRedirectToLogin() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void homePage_whenLoggedIn_shouldReturn200() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk());
    }
}
