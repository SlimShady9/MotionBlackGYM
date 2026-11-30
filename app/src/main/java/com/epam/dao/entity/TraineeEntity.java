package com.epam.dao.entity;


import java.util.Date;

import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * TraineeEntity
 */

@Entity
@Getter
@Setter
@ToString
public class TraineeEntity extends UserEntity{

    private Date dateOfBirth;

    private String address;


}
