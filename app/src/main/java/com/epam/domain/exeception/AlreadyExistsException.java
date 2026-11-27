package com.epam.domain.exeception;


public class AlreadyExistsException extends RuntimeException{

    public AlreadyExistsException(String entityName, String id) {
        super(String.format("Entity %s already exists in storage: %s",entityName, id));
    }

}
