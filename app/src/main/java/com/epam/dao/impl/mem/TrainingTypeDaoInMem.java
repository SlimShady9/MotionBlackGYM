package com.epam.dao.impl.mem;

import java.util.List;

import com.epam.dao.TrainingTypeDao;
import com.epam.domain.TrainingType;

public class TrainingTypeDaoInMem implements TrainingTypeDao {
    @Override
    public List<Entry> getAll() {
        return List.of(new Entry(1, TrainingType.WEIGHTS), new Entry(2, TrainingType.AREOBICS),
            new Entry(3, TrainingType.YOGA));
    }
}
