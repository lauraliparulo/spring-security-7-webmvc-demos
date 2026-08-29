package de.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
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
            .andExpect(jsonPath("$.issuer").value("http://localhost:8080"))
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

    @Test
    void serviceClientToken_canCallAlbumsApi() throws Exception {
        var tokenResponse = mockMvc.perform(post("/oauth2/token")
                .with(httpBasic("service-client", "service-secret"))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("grant_type", "client_credentials")
                .param("scope", "albums.read"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.access_token").isString())
            .andReturn();
        var accessToken = com.jayway.jsonpath.JsonPath
            .read(tokenResponse.getResponse().getContentAsString(), "$.access_token");

        mockMvc.perform(get("/api/albums").header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    // ── Application (form-login) chain ────────────────────────────────────────

    @Test
    void homePage_whenNotLoggedIn_shouldRedirectToLogin() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void homePage_whenLoggedIn_shouldReturn200() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk());
    }
}
