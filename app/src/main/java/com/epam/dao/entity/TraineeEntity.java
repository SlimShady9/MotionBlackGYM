package com.epam.dao.entity;


import java.util.Date;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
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

    @ManyToMany
    @JoinTable(name = "trainee_trainer",
        joinColumns = @JoinColumn(name = "trainee_id"),
        inverseJoinColumns = @JoinColumn(name = "trainer_id"))
    @ToString.Exclude
    private Set<TrainerEntity> trainers = new HashSet<>();

}
