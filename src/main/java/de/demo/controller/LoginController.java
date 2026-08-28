package de.demo.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import de.demo.totp.GoogleTOTPService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;


@Controller
public class LoginController {

    private final GoogleTOTPService totpService;

    public LoginController(GoogleTOTPService totpService) {
        this.totpService = totpService;
    }
    @PostMapping("/login/otp")
    public void otp(@RequestParam String code, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        if (!totpService.verifyCode(username, code)) {
            response.sendRedirect("/otp?error");
            return;
        }

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                username,
                null,
                List.of(
                        new SimpleGrantedAuthority(FactorGrantedAuthority.PASSWORD_AUTHORITY),
                        new SimpleGrantedAuthority(FactorGrantedAuthority.OTT_AUTHORITY)));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        request.getSession(true).setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                SecurityContextHolder.getContext());
        response.sendRedirect("/");
    }

    @GetMapping("/otp")
    public String otp2() {
        return "otp";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }
}

