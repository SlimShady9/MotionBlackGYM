package com.epam.domain;

import java.time.Instant;
import java.util.Objects;

public record RevokedToken(String tokenId, Instant expiresAt) {
    public RevokedToken {
        validateTokenId(tokenId);
        Objects.requireNonNull(expiresAt, "Token expiration is required");
    }

    public static void validateTokenId(String tokenId) {
        if (tokenId == null || tokenId.isBlank() || tokenId.length() > 255) {
            throw new IllegalArgumentException("Token ID must contain between 1 and 255 characters");
        }
    }
}
