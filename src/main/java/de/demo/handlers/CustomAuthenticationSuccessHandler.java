package de.demo.handlers;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import de.demo.totp.GoogleTOTPService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final GoogleTOTPService totpService;
    private static final Logger LOGGER =
            LoggerFactory.getLogger(CustomAuthenticationSuccessHandler.class);

    public CustomAuthenticationSuccessHandler(GoogleTOTPService totpService) {
        this.totpService = totpService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
            Authentication authentication) throws IOException {

        var authorities = authentication.getAuthorities();

        boolean hasPassword = authorities.stream()
                .anyMatch(a -> a.getAuthority()
                        .equals(FactorGrantedAuthority.PASSWORD_AUTHORITY));

        boolean hasOtt = authorities.stream()
                .anyMatch(a -> a.getAuthority()
                        .equals(FactorGrantedAuthority.OTT_AUTHORITY));

        LOGGER.info("Authentication successful for user: {}", authentication.getName());
        if (hasPassword && !hasOtt) {
            if (totpService.getSecret(authentication.getName()) == null) {
                totpService.generateSecret(authentication.getName());
            }
            response.sendRedirect("/otp");
        } else {
            response.sendRedirect("/");
        }
    }
}
