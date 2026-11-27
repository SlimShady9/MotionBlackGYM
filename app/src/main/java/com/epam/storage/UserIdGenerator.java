package com.epam.storage;

import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import com.epam.domain.Trainee;
import com.epam.domain.Trainer;


/**
 * UserIdGenerator
 */

public class UserIdGenerator {


    private final AtomicInteger refMaxVal;

    public UserIdGenerator(
        Map<Integer, Trainer> trainerData,
        Map<Integer, Trainee> traineeData
    ) {
        refMaxVal = new AtomicInteger(Math.max(
            getMaxId(traineeData.keySet()),
            getMaxId(trainerData.keySet())
        ));

    }

    public Integer getNextId() {
        return refMaxVal.incrementAndGet();
    }


    private Integer getMaxId(Set<Integer> ids) {
        return ids.stream().max(Comparator.naturalOrder()).orElse(0);
    }

}
