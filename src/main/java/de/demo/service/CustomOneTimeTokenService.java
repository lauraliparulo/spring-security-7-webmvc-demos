package de.demo.service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ott.DefaultOneTimeToken;
import org.springframework.security.authentication.ott.GenerateOneTimeTokenRequest;
import org.springframework.security.authentication.ott.OneTimeToken;
import org.springframework.security.authentication.ott.OneTimeTokenAuthenticationToken;
import org.springframework.security.authentication.ott.OneTimeTokenService;
import org.springframework.stereotype.Component;

@Component
public class CustomOneTimeTokenService implements OneTimeTokenService {

    private final Map<String, OneTimeToken> store = new ConcurrentHashMap<>();

        private static final Logger log =
            LoggerFactory.getLogger(CustomOneTimeTokenService.class);

    @Override
    public OneTimeToken generate(GenerateOneTimeTokenRequest request) {

        // ✅ your manual token
        String tokenValue = "123456"; // or inject your own logic

        OneTimeToken token = new DefaultOneTimeToken(
                tokenValue,
                request.getUsername(),
                Instant.now().plusSeconds(300) // expiry
        );

        log.info("Generating OTP for user: {} -> {}", request.getUsername(), tokenValue);
        store.put(tokenValue, token);

        return token;
    }

    @Override
    public OneTimeToken consume(OneTimeTokenAuthenticationToken authenticationToken) {

        OneTimeToken token = store.remove(authenticationToken.getTokenValue());

        if (token == null) {
            throw new BadCredentialsException("Invalid token");
        }

        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw new BadCredentialsException("Token expired");
        }

        return token;
    }
}
