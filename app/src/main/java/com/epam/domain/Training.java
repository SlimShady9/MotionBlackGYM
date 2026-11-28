package com.epam.domain;

import java.util.Date;

import lombok.Data;

@Data
public class Training {

    private Integer trainingId;
    private Trainee trainee;
    private Trainer trainer;
    private String trainingName;
    private TrainingType trainingType;
    private Date date;
    // Training duration, in millis
    private Long trainingDuration;

}
