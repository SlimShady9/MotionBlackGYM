package com.epam.domain;


import java.util.Date;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Trainee extends User {


    private Date dateOfBirth;
    private String address;


}
