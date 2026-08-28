package de.demo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import de.demo.totp.GoogleTOTPService;

class GoogleTOTPServiceTest {

    private final GoogleTOTPService totpService = new GoogleTOTPService();

    @Test
    void generatesAndStoresSecretWithPngQrCode() {
        String secret = totpService.generateSecret("alice");

        assertThat(totpService.getSecret("alice")).isEqualTo(secret);
        assertThat(totpService.qr(secret, "alice")).startsWith("data:image/png;base64,");
    }

    @Test
    void rejectsUnknownAndMalformedCodes() {
        totpService.generateSecret("alice");

        assertThat(totpService.verifyCode("unknown", "123456")).isFalse();
        assertThat(totpService.verifyCode("alice", "invalid")).isFalse();
    }
}