package de.demo.filters;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.web.csrf.CsrfToken;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

public class CsrfTokenLogger implements Filter {

    private static final Logger LOGGER = LoggerFactory.getLogger(CsrfTokenLogger.class);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain filterChain)
            throws IOException, ServletException {
        var token = (CsrfToken) request.getAttribute("_csrf");
        if (token != null) {
            LOGGER.debug("CSRF token is present");
        }

        filterChain.doFilter(request, response);
    }
}
