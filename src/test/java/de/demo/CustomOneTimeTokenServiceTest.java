package de.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ott.GenerateOneTimeTokenRequest;
import org.springframework.security.authentication.ott.OneTimeToken;
import org.springframework.security.authentication.ott.OneTimeTokenAuthenticationToken;

import de.demo.service.CustomOneTimeTokenService;

class CustomOneTimeTokenServiceTest {

    private final CustomOneTimeTokenService tokenService = new CustomOneTimeTokenService();

    @Test
    void generatedTokenCanBeConsumedOnlyOnce() {
        OneTimeToken generatedToken = tokenService.generate(new GenerateOneTimeTokenRequest("alice"));
        OneTimeTokenAuthenticationToken authentication =
                new OneTimeTokenAuthenticationToken(generatedToken.getTokenValue());

        OneTimeToken consumedToken = tokenService.consume(authentication);

        assertThat(generatedToken.getTokenValue()).matches("\\d{6}");
        assertThat(consumedToken.getUsername()).isEqualTo("alice");
        assertThatThrownBy(() -> tokenService.consume(authentication))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid token");
    }
}