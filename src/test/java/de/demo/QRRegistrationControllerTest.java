package de.demo;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import de.demo.controller.QRRegistrationController;
import de.demo.entity.user.UserAccount;
import de.demo.repo.UserAccountRepository;
import de.demo.totp.GoogleTOTPService;

@WebMvcTest(QRRegistrationController.class)
class QRRegistrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GoogleTOTPService totpService;

    @MockitoBean
    private UserAccountRepository userAccountRepository;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @Test
    @WithMockUser
    void registrationPersistsEncodedCredentialsAndCreatesAuthenticatorSecret() throws Exception {
        given(userAccountRepository.findByUsername("alice")).willReturn(Optional.empty());
        given(passwordEncoder.encode("password")).willReturn("encoded-password");
        given(totpService.generateSecret("alice")).willReturn("authenticator-secret");

        mockMvc.perform(post("/register")
                .param("username", "alice")
                .param("password", "password")
                .with(csrf()))
                .andExpect(redirectedUrl("/qr?username=alice"));

        verify(userAccountRepository).save(argThat(user -> user.getUsername().equals("alice")
                && user.getPassword().equals("encoded-password")
                && user.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_USER"))));
        verify(totpService).generateSecret("alice");
    }

    @Test
    @WithMockUser
    void rejectsDuplicateUsername() throws Exception {
        given(userAccountRepository.findByUsername("alice"))
                .willReturn(Optional.of(new UserAccount("alice", "encoded-password", "ROLE_USER")));

        mockMvc.perform(post("/register")
                .param("username", "alice")
                .param("password", "password")
                .with(csrf()))
                .andExpect(redirectedUrl("/register?error=duplicate"));
    }
}