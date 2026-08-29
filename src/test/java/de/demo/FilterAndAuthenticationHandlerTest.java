package de.demo;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;

import de.demo.filters.AuthenticationLoggingFilter;
import de.demo.filters.CsrfTokenLogger;
import de.demo.filters.RequestValidationFilter;
import de.demo.handlers.CustomAuthenticationSuccessHandler;
import jakarta.servlet.FilterChain;

class FilterAndAuthenticationHandlerTest {

    @Test
    void requestValidationRejectsMissingRequestId() throws Exception {
        var response = new MockHttpServletResponse();
        var filterChain = mock(FilterChain.class);

        new RequestValidationFilter().doFilter(new MockHttpServletRequest(), response, filterChain);

        assertThat(response.getStatus()).isEqualTo(400);
        verify(filterChain, never()).doFilter(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void requestValidationContinuesWhenRequestIdIsPresent() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader("Request-Id", "request-123");
        var response = new MockHttpServletResponse();
        var filterChain = mock(FilterChain.class);

        new RequestValidationFilter().doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void loggingFiltersContinueWhenOptionalHeadersAndTokensAreAbsent() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        var filterChain = mock(FilterChain.class);

        new AuthenticationLoggingFilter().doFilter(request, response, filterChain);
        new CsrfTokenLogger().doFilter(request, response, filterChain);

        verify(filterChain, times(2)).doFilter(request, response);
    }

    @Test
    void successfulAuthenticationRedirectsToHomePage() throws Exception {
        var response = new MockHttpServletResponse();

        new CustomAuthenticationSuccessHandler().onAuthenticationSuccess(new MockHttpServletRequest(), response,
                new TestingAuthenticationToken("alice", "password"));

        assertThat(response.getRedirectedUrl()).isEqualTo("/");
    }
}