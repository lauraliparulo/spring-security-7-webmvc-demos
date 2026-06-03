package de.demo.handlers;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.ott.OneTimeToken;
import org.springframework.security.web.authentication.ott.OneTimeTokenGenerationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class CustomOneTimeTokenGenerationSuccessHandler
        implements OneTimeTokenGenerationSuccessHandler {

    // ✅ Inject services if needed
    // private final EmailService emailService;

        
    private static final Logger log =
            LoggerFactory.getLogger(CustomOneTimeTokenGenerationSuccessHandler.class);
            
    public CustomOneTimeTokenGenerationSuccessHandler() {
        // this.emailService = emailService;
    }

		private static final String TOKEN_TEMPLATE = """
				********************************************************

				Use this one-time token: %s

				********************************************************""";



    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       OneTimeToken oneTimeToken)
            throws IOException, ServletException {

        // ✅ Extract OTP value
        String otp = oneTimeToken.getTokenValue();

        // ✅ Get username (VERY IMPORTANT)
        String username = oneTimeToken.getUsername(); 
        // (Spring stores the principal inside the token)

        // ✅ Logging (replace with proper logger in production)

   log.info("OTP generated for user: " + username + " -> " + otp);
        
   // ✅ Print to console
        log.info("=== GENERATED OTP === " + otp);

        // ✅ OPTIONAL: store OTP in session (debug/testing)
        request.getSession().setAttribute("GENERATED_OTP", otp);

        // ✅ TODO (production): send OTP
        // emailService.sendOtp(username, otp);
        // smsService.sendOtp(phoneNumber, otp);

        // ✅ Redirect to OTP input page
//        response.sendRedirect("/otp");

         System.out.println(String.format(TOKEN_TEMPLATE, oneTimeToken.getTokenValue()));
		response.sendRedirect("/otp");
    }

}
