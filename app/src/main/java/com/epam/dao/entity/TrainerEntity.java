package com.epam.dao.entity;


import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

/**
 * TrainerEntity
 */

@Entity
@Getter
@Setter
public class TrainerEntity extends UserEntity{

    @ManyToOne(optional = false)
    @JoinColumn(nullable = false)
    private TrainingTypeEntity specialization;

}
