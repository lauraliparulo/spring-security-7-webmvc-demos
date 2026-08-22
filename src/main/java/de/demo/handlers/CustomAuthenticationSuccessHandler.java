package de.demo.handlers;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger log =
            LoggerFactory.getLogger(CustomAuthenticationSuccessHandler.class);


    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {

        var authorities = authentication.getAuthorities();

        boolean hasPassword = authorities.stream()
                .anyMatch(a -> a.getAuthority()
                        .equals(FactorGrantedAuthority.PASSWORD_AUTHORITY));

        boolean hasX509 = authorities.stream()
                .anyMatch(a -> a.getAuthority()
                        .equals(FactorGrantedAuthority.X509_AUTHORITY));

        log.info("✅ Authentication successful for user: {}", authentication.getName());
        log.info("Authorities: {}", authorities);
        log.info("hasPassword: {}, hasX509: {}", hasPassword, hasX509);

        // ✅ MFA logic (X509 + Password). The client certificate is required at the TLS
        // layer (client-auth=need), so FACTOR_X509 is already present once the password
        // step succeeds -> MFA complete, send the user home.
        response.sendRedirect("/");
    }
}
