package com.epam.security.jwt;

import java.text.ParseException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

public final class JwtService {

    private final MACSigner signer;
    private final MACVerifier verifier;

    public JwtService(String base64Secret) {
        Objects.requireNonNull(base64Secret, "security.jwt.secret is required");
        byte[] secret;
        try {
            secret = Base64.getDecoder().decode(base64Secret);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("security.jwt.secret must be Base64 encoded", exception);
        }
        if (secret.length < 32) {
            throw new IllegalArgumentException("security.jwt.secret must contain at least 256 bits");
        }
        try {
            signer = new MACSigner(secret);
            verifier = new MACVerifier(secret);
        } catch (JOSEException exception) {
            throw new IllegalArgumentException("security.jwt.secret is not a valid HS256 key", exception);
        }
    }

    public String createToken(String subject, Instant expiresAt) {
        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException("JWT subject must not be blank");
        }
        Objects.requireNonNull(expiresAt, "JWT expiration is required");
        Instant expiration = expiresAt.truncatedTo(ChronoUnit.SECONDS);
        Instant now = Instant.now();
        if (!expiration.isAfter(now)) {
            throw new IllegalArgumentException("JWT expiration must be in the future");
        }
        var claims = new JWTClaimsSet.Builder()
            .subject(subject)
            .issueTime(Date.from(now))
            .expirationTime(Date.from(expiration))
            .jwtID(UUID.randomUUID().toString())
            .build();
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            jwt.sign(signer);
        } catch (JOSEException exception) {
            throw new IllegalStateException("Could not sign JWT", exception);
        }
        return jwt.serialize();
    }

    public Optional<VerifiedToken> verify(String token) {
        try {
            var jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm()) || !jwt.verify(verifier)) {
                return Optional.empty();
            }
            var claims = jwt.getJWTClaimsSet();
            Instant now = Instant.now();
            Date expiration = claims.getExpirationTime();
            Date notBefore = claims.getNotBeforeTime();
            String subject = claims.getSubject();
            String tokenId = claims.getJWTID();
            if (expiration == null || !expiration.toInstant().isAfter(now)
                || (notBefore != null && notBefore.toInstant().isAfter(now))
                || subject == null || subject.isBlank()
                || tokenId == null || tokenId.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(new VerifiedToken(subject, tokenId, expiration.toInstant()));
        } catch (ParseException | JOSEException exception) {
            return Optional.empty();
        }
    }

    public record VerifiedToken(String subject, String tokenId, Instant expiresAt) {}
}
