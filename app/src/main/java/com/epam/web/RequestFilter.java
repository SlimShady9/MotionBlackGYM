package com.epam.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;

import org.slf4j.MDC;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.epam.domain.exeception.InvalidCredentialsExcepcion;
import com.epam.domain.exeception.InactiveUserException;
import com.epam.dto.request.Credentials;
import com.epam.service.AuthenticationService;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public final class RequestFilter implements Filter {
    public static final String CREDENTIALS = "com.epam.web.RequestFilter.credentials";
    private static final Logger log = LoggerFactory.getLogger(RequestFilter.class);
    private static final Set<String> FILTER_NAMES = Set.of("from", "to", "trainerName", "traineeName", "trainingType");
    private final AuthenticationService authentication;

    public RequestFilter(AuthenticationService authentication) {
        this.authentication = authentication;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
        throws IOException, ServletException {
        var http = (HttpServletRequest) request;
        var out = (HttpServletResponse) response;
        var id = UUID.randomUUID().toString();
        MDC.put("transactionId", id);
        out.setHeader("X-Transaction-Id", id);
        out.setHeader("Cache-Control", "no-store");
        try {
            log.debug("HTTP request content type={}, content length={}, query parameter names={}",
                http.getContentType(), http.getContentLengthLong(), http.getParameterMap().keySet().stream()
                    .filter(FILTER_NAMES::contains).toList());
            if (requiresAuthentication(http)) {
                var credentials = parse(http.getHeader("Authorization"));
                if (credentials == null || !authenticate(credentials)) {
                    log.warn("Request rejected: authentication failed");
                    out.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    out.setHeader("WWW-Authenticate", "Basic realm=\"MotionBlackGYM\", charset=\"UTF-8\"");
                    out.setContentType("application/problem+json");
                    out.getWriter().write("{\"type\":\"about:blank\",\"title\":\"Unauthorized\",\"status\":401}");
                    return;
                }
                http.setAttribute(CREDENTIALS, credentials);
            }
            chain.doFilter(request, response);
        } finally {
            log.info("HTTP {} {} returned {}", http.getMethod(), http.getRequestURI(), out.getStatus());
            MDC.remove("transactionId");
        }
    }

    private static boolean requiresAuthentication(HttpServletRequest request) {
        var path = request.getRequestURI().substring(request.getContextPath().length());
        return !(request.getMethod().equals("POST") && (path.equals("/api/trainees") || path.equals("/api/trainers")));
    }

    private boolean authenticate(Credentials credentials) {
        try {
            authentication.validateCredentials(credentials.username(), credentials.password());
            return true;
        } catch (InvalidCredentialsExcepcion | InactiveUserException exception) {
            return false;
        }
    }

    private static Credentials parse(String header) {
        if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6)) return null;
        try {
            var decoded = new String(Base64.getDecoder().decode(header.substring(6)), StandardCharsets.UTF_8);
            var separator = decoded.indexOf(':');
            if (separator <= 0 || separator == decoded.length() - 1 || decoded.substring(0, separator).isBlank()) return null;
            return new Credentials(decoded.substring(0, separator), decoded.substring(separator + 1));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
