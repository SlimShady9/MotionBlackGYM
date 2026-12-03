package com.epam.dao;

import java.util.List;

import com.epam.domain.TrainingType;

public interface TrainingTypeDao {
    record Entry(Integer id, TrainingType name) {}

    List<Entry> getAll();
}
