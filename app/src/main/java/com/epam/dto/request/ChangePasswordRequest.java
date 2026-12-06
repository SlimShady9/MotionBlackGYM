package com.epam.dto.request;

/**
 * ChangePasswordRequest
 */
public record ChangePasswordRequest(
    String username,
    String password,
    String newPassword
) {
    @Override
    public String toString() {
        return "ChangePasswordRequest[username=" + username + ", password=[REDACTED], newPassword=[REDACTED]]";
    }
}
