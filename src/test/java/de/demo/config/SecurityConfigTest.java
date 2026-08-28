package de.demo.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.security.cert.X509Certificate;

import javax.security.auth.x500.X500Principal;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;

class SecurityConfigTest {

    @Test
    void extractsCommonNameFromClientCertificate() {
        X509Certificate certificate = certificateWithSubject("O=Example, CN=alice");

        assertThat(SecurityConfig.extractCn(certificate)).isEqualTo("alice");
    }

    @Test
    void rejectsCertificateWithoutCommonName() {
        X509Certificate certificate = certificateWithSubject("O=Example");

        assertThatThrownBy(() -> SecurityConfig.extractCn(certificate))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("No CN found in certificate");
    }

    private X509Certificate certificateWithSubject(String subject) {
        X509Certificate certificate = mock(X509Certificate.class);
        when(certificate.getSubjectX500Principal()).thenReturn(new X500Principal(subject));
        return certificate;
    }
}