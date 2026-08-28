package de.demo;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

import de.demo.totp.TotpService;

class TotpServiceTest {

    private final TotpService totpService = new TotpService();

    @Test
    void generatesASecretAndPngQrDataUri() {
        String secret = totpService.generateSecret();

        String qrCode = totpService.qr(secret, "alice");

        assertThat(secret).isNotBlank();
        assertThat(qrCode).startsWith("data:image/png;base64,");
    }
}