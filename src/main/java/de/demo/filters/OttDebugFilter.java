package de.demo.filters;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse; 

public class OttDebugFilter extends OncePerRequestFilter {

    private static final Logger log =
            LoggerFactory.getLogger(OttDebugFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        String method = request.getMethod();
log.info("OTT DEBUG FILTER");
        if (path.contains("/ott")) {
            log.info("🔥 OTT DEBUG FILTER HIT -> {} {}", method, path);

            var auth = SecurityContextHolder.getContext().getAuthentication();

            if (auth == null) {
                log.warn("❌ No authentication present");
            } else {
                log.info("✅ OTT -> Auth user: {}", auth.getName());
                log.info("✅ OTT -> Authorities: {}", auth.getAuthorities());
            }

           // log.info("✅ CSRF token param: {}", request.getParameter("_csrf"));
        }

        filterChain.doFilter(request, response);
    }
}  

