package com.epam.service.util;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    private final PasswordHasher passwordHasher = new PasswordHasher();

    @Test
    void hashesWithSaltAndVerifiesOnlyTheOriginalPassword() {
        var firstHash = passwordHasher.hashPassword("generated-password");
        var secondHash = passwordHasher.hashPassword("generated-password");

        assertNotEquals("generated-password", firstHash);
        assertNotEquals(firstHash, secondHash);
        assertTrue(passwordHasher.matches("generated-password", firstHash));
        assertFalse(passwordHasher.matches("different-password", firstHash));
    }
}
