package com.epam.service.util;

import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Autowired;

import com.epam.dao.TraineeDao;
import com.epam.dao.TrainerDao;
import com.epam.domain.User;

public class UsernameGenerator {

    private TraineeDao traineeDao;
    private TrainerDao trainerDao;

    public String generateUsername(String firstName, String lastName) {
        return generateUsername(firstName, lastName, null);
    }

    public String generateUsername(String firstName, String lastName, User excludedUser) {
        if (firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("First name and last name must not be blank");
        }

        var existing = Stream.concat(traineeDao.getAll().stream(), trainerDao.getAll().stream())
            .filter(user -> excludedUser == null || user != excludedUser
                && (excludedUser.getUserId() == null || !Objects.equals(user.getUserId(), excludedUser.getUserId())))
            .map(User::getUserName)
            .filter(name -> name != null)
            .map(name -> name.toLowerCase(Locale.ROOT))
            .collect(Collectors.toSet());

        var base = firstName + "." + lastName;
        var candidate = base;
        long suffix = 1;
        while (existing.contains(candidate.toLowerCase(Locale.ROOT))) {
            candidate = base + suffix++;
        }
        return candidate;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }
}
