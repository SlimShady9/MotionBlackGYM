package com.epam.dao.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;

/**
 * TrainingTypeEntity
 */

@Entity
@Data
public class TrainingTypeEntity {

    @Id
    private Integer trainingId;

    @Column(nullable = false, unique = true)
    private String name;



}
