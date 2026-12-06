package com.epam.service.util.validator;

public final class UserValidator {

    private UserValidator() {}

    public static void validateNames(String firstName, String lastName) {
        if (firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("First name and last name must not be blank");
        }
    }

    public static void validateId(Integer userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID must not be null");
        }
    }
}
