package com.epam.domain.exeception;

public class StateConflictException extends IllegalStateException {
    public StateConflictException(String message) {
        super(message);
    }
}
