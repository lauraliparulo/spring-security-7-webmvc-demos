package de.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import de.demo.entity.user.UserAccount;
import de.demo.repo.UserAccountRepository;
import de.demo.totp.GoogleTOTPService;

@ExtendWith(MockitoExtension.class)
class GoogleTOTPServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @InjectMocks
    private GoogleTOTPService totpService;

    @Test
    void generatesAndPersistsSecretWithPngQrCode() {
        UserAccount user = new UserAccount("alice", "encoded-password", "ROLE_USER");
        when(userAccountRepository.findByUsername("alice")).thenReturn(java.util.Optional.of(user));

        String secret = totpService.generateSecret("alice");

        assertThat(user.getGoogleAuthenticatorSecret()).isEqualTo(secret);
        assertThat(totpService.qr(secret, "alice")).startsWith("data:image/png;base64,");
        verify(userAccountRepository).saveAndFlush(user);
    }

    @Test
    void rejectsUnknownAndMalformedCodes() {
        assertThat(totpService.verifyCode("unknown", "123456")).isFalse();
        assertThat(totpService.verifyCode("unknown", "invalid")).isFalse();
    }
}