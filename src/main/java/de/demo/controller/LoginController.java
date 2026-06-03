package de.demo.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.ott.OneTimeToken;
import org.springframework.security.authentication.ott.OneTimeTokenAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import de.demo.service.CustomOneTimeTokenService;
import de.demo.totp.TotpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;


@Controller
public class LoginController {

    @Autowired
CustomOneTimeTokenService tokenService;

@Autowired
TotpService totpService;
  
@PostMapping("/login/otp")
public void otp(@RequestParam String code, HttpServletRequest request, HttpServletResponse response) throws Exception {


    String username =
        SecurityContextHolder.getContext().getAuthentication().getName();

    boolean valid = totpService.verifyCode(username, code);

    if (!valid) {
        response.sendRedirect("/otp?error");
        return;
    }

    Authentication auth =
        new UsernamePasswordAuthenticationToken(
            username,
            null,
            List.of(
                new SimpleGrantedAuthority(FactorGrantedAuthority.PASSWORD_AUTHORITY),
                new SimpleGrantedAuthority(FactorGrantedAuthority.OTT_AUTHORITY)
            )
        );

    SecurityContextHolder.getContext().setAuthentication(auth);

    request.getSession(true).setAttribute(
        HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
        SecurityContextHolder.getContext()
    );

    response.sendRedirect("/");


}


     @GetMapping("/otp")
    public String otp2() {
        return "otp";   // otp.mustache
    }


    
@PostMapping("/ott/generate")
public void generateOtt(HttpServletRequest request,
                        HttpServletResponse response) throws Exception {

    request.getRequestDispatcher("/login/ott")
           .forward(request, response);
}


    @GetMapping("/login")
    public String login() {
        return "login"; // login.mustache
    }

// @Bean
// 	Customizer<HttpSecurity> ottLogin() {
// 		// @formatter:off
// 		return (http) -> http
// 			.authorizeHttpRequests((authz) -> authz.requestMatchers("/login/otp").permitAll())
// 			.oneTimeTokenLogin((ott) -> ott.loginPage("/login/otp"));
// 		// @formatter:on
// 	}

}

