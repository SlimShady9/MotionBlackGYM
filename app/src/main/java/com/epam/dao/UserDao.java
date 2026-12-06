package com.epam.dao;

import java.util.Optional;

public interface UserDao<T> {

    public Optional<T> findByUsername(String userName);


}
