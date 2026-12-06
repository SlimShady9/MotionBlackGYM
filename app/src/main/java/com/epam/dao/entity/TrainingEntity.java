package com.epam.dao.entity;


import java.util.Date;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * TrainingEntity
 */

@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class TrainingEntity {

    @Id
    @EqualsAndHashCode.Include
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Integer trainingId;

    @ManyToMany
    @JoinTable
    @OrderColumn
    private List<TraineeEntity> trainees;

    @ManyToOne(optional = false)
    @JoinColumn(nullable = false)
    private TrainerEntity trainer;

    @ManyToOne(optional = false)
    @JoinColumn(nullable = false)
    private TrainingTypeEntity trainingType;

    @Column(nullable = false)
    private String trainingName;

    @Column(nullable = false)
    private Date trainingDate;

    @Column(nullable = false)
    private Long trainingDuration;
}
