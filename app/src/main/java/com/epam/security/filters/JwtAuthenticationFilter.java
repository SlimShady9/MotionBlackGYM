package com.epam.security.filters;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.epam.security.jwt.JwtService;
import com.epam.service.AuthenticationService;
import com.epam.service.RevokedTokenService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public final class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final AuthenticationService authenticationService;
    private final RevokedTokenService revokedTokenService;

    public JwtAuthenticationFilter(
        JwtService jwtService, AuthenticationService authenticationService, RevokedTokenService revokedTokenService
    ) {
        this.jwtService = jwtService;
        this.authenticationService = authenticationService;
        this.revokedTokenService = revokedTokenService;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authorization.substring(7).trim();
        if (token.isEmpty() || !authenticate(token)) {
            reject(response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean authenticate(String token) {
        var verifiedToken = jwtService.verify(token);
        if (verifiedToken.isEmpty()) {
            return false;
        }
        if (revokedTokenService.isRevoked(verifiedToken.get().tokenId())) {
            return false;
        }
        int userId;
        try {
            userId = Integer.parseInt(verifiedToken.get().subject());
        } catch (NumberFormatException exception) {
            return false;
        }
        if (userId <= 0 || authenticationService.findActiveUserById(userId).isEmpty()) {
            return false;
        }
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
            Integer.toString(userId), null, List.of()
        );
        authentication.setDetails(verifiedToken.get());
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        return true;
    }

    private static void reject(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setHeader("WWW-Authenticate", "Bearer error=\"invalid_token\"");
        response.setContentType("application/problem+json");
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"Unauthorized\",\"status\":401}");
    }
}
