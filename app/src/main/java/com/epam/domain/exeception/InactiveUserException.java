package com.epam.domain.exeception;

public class InactiveUserException extends IllegalStateException {
    public InactiveUserException() {
        super("Cannot login, user is inactive");
    }
}
