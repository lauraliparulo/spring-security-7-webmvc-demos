package de.demo.handlers;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import de.demo.totp.GoogleTOTPService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    
    @Autowired
    GoogleTOTPService totpService;
    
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

        boolean hasOtt = authorities.stream()
                .anyMatch(a -> a.getAuthority()
                        .equals(FactorGrantedAuthority.OTT_AUTHORITY));

  
  log.info("✅ Authentication successful for user: {}", authentication.getName());
        log.info("Authorities: {}", authorities);
        log.info("hasPassword: {}, hasOTT: {}", hasPassword, hasOtt);


        // ✅ MFA logic
        if (hasPassword && !hasOtt) {
            // User logged in with password, needs OTP


  String secret = totpService.getSecret(authentication.getName());

    if (secret == null) {
        secret = totpService.generateSecret(authentication.getName());
    }

            response.sendRedirect("/otp");
        
        } 
      //  else {
 
        // ✅ Fully authenticated
 //       System.out.println("✅ Fully authenticated → redirecting to home");
 //       response.sendRedirect("/");

        //  }
    }
}
