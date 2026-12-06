package com.epam.domain;

import java.util.Date;
import java.util.List;

import lombok.Data;

@Data
public class Training {

    private Integer trainingId;
    private List<Trainee> trainees = List.of();
    private Trainer trainer;
    private String trainingName;
    private TrainingType trainingType;
    private Date date;
    // Training duration, in millis
    private Long trainingDuration;

}
