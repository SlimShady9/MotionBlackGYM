package com.epam.domain;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public abstract class User {

    @EqualsAndHashCode.Include
    private Integer userId;

    private String firstName;

    private String lastName;

    @EqualsAndHashCode.Include
    private String userName;

    @ToString.Exclude
    private String password;

    private Boolean isActive;

}
