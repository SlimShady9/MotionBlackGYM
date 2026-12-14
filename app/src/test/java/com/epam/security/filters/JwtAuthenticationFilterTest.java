package com.epam.security.filters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.security.core.context.SecurityContextHolder;

import com.epam.security.jwt.JwtService;
import com.epam.domain.Trainee;
import com.epam.service.AuthenticationService;
import com.epam.service.RevokedTokenService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

class JwtAuthenticationFilterTest {

    private static final byte[] SECRET = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesValidBearerToken() throws Exception {
        var authentication = mock(AuthenticationService.class);
        when(authentication.findActiveUserById(1)).thenReturn(Optional.of(new Trainee()));
        var filter = new JwtAuthenticationFilter(service(), authentication, mock(RevokedTokenService.class));
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token(new Date(System.currentTimeMillis() + 60_000)));
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("1", SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        assertNotNull(chain.getRequest());
    }

    @Test
    void rejectsExpiredBearerToken() throws Exception {
        var filter = new JwtAuthenticationFilter(service(), mock(AuthenticationService.class), mock(RevokedTokenService.class));
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token(new Date(System.currentTimeMillis() - 1_000)));
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
        assertEquals("Bearer error=\"invalid_token\"", response.getHeader("WWW-Authenticate"));
        assertNull(chain.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void rejectsValidTokenForUnavailableUser() throws Exception {
        var authentication = mock(AuthenticationService.class);
        when(authentication.findActiveUserById(1)).thenReturn(Optional.empty());
        var filter = new JwtAuthenticationFilter(service(), authentication, mock(RevokedTokenService.class));
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token(new Date(System.currentTimeMillis() + 60_000)));
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
        assertNull(chain.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void signsAndVerifiesTokensWithUniqueIds() {
        var service = service();
        var expiry = Instant.now().plusSeconds(120);
        var first = service.verify(service.createToken("trainee.user", expiry)).orElseThrow();
        var second = service.verify(service.createToken("trainee.user", expiry)).orElseThrow();
        assertEquals("trainee.user", first.subject());
        assertTrue(first.expiresAt().isAfter(Instant.now()));
        org.junit.jupiter.api.Assertions.assertNotEquals(first.tokenId(), second.tokenId());
    }

    @Test
    void rejectsTokensSignedWithAnotherKeyAndInvalidExpiry() {
        var service = service();
        var other = new JwtService(Base64.getEncoder().encodeToString(
            "abcdef0123456789abcdef0123456789".getBytes(StandardCharsets.UTF_8)));
        var token = other.createToken("user", Instant.now().plusSeconds(60));
        assertTrue(service.verify(token).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.createToken("user", Instant.now()));
    }

    private static JwtService service() {
        return new JwtService(Base64.getEncoder().encodeToString(SECRET));
    }

    private static String token(Date expiration) throws Exception {
        var claims = new JWTClaimsSet.Builder()
            .subject("1")
            .issueTime(new Date())
            .expirationTime(expiration)
            .jwtID("token-id")
            .build();
        var signedJwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        signedJwt.sign(new MACSigner(SECRET));
        return signedJwt.serialize();
    }
}
