package com.epam.domain.exeception;


public class EntityNotFoundException extends RuntimeException{

    public EntityNotFoundException(String className) {
        super(String.format("Entity not found for entity: %s", className));
    }

}
