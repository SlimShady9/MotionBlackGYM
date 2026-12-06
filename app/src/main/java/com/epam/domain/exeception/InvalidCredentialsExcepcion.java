package com.epam.domain.exeception;

/**
 * InvalidCredentialsExcepcion
 */
public class InvalidCredentialsExcepcion extends RuntimeException{

    public InvalidCredentialsExcepcion(String username) {
        super(String.format("Invalid credentials for username: %s", username));
    }

}
