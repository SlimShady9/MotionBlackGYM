package com.epam.dao.entity;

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

    private String name;



}
