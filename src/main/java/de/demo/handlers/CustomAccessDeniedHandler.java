package de.demo.handlers;

import java.io.IOException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exc) throws IOException {
        var authorities = SecurityContextHolder.getContext().getAuthentication().getAuthorities();
        boolean hasX509 = authorities.stream()
                .anyMatch(authority -> authority.getAuthority().equals(FactorGrantedAuthority.X509_AUTHORITY));
        boolean hasPassword = authorities.stream()
                .anyMatch(authority -> authority.getAuthority().equals(FactorGrantedAuthority.PASSWORD_AUTHORITY));

        if (hasX509 && !hasPassword) {
            response.sendRedirect("/login");
            return;
        }

        response.sendRedirect("/accessdenied");
    }
}