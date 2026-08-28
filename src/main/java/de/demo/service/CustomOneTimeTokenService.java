package de.demo.service;

import java.security.SecureRandom;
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
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Logger log =
            LoggerFactory.getLogger(CustomOneTimeTokenService.class);

    @Override
    public OneTimeToken generate(GenerateOneTimeTokenRequest request) {

        String tokenValue = "%06d".formatted(RANDOM.nextInt(1_000_000));

        OneTimeToken token = new DefaultOneTimeToken(
                tokenValue,
                request.getUsername(),
                Instant.now().plusSeconds(300)
        );

        log.info("Generated one-time token for user {}: {}", request.getUsername(), tokenValue);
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
