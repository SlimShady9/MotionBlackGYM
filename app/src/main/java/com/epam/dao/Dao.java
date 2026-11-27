package com.epam.dao;

import java.util.List;
import java.util.Optional;

public interface Dao<T> {

    public Optional<T> get(Integer id);

    List<T> getAll();

    void save(T entity);

    void update(T entity);

    void delete(T entity);

}
