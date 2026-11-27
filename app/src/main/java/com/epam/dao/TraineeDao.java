package com.epam.dao;

import java.util.List;
import java.util.Optional;

import com.epam.domain.Trainee;

public interface TraineeDao extends Dao<Trainee> {


	@Override
	public Optional<Trainee> get(Integer id);

	@Override
	public List<Trainee> getAll();

	@Override
	public void update(Trainee entity);

	@Override
	public void delete(Trainee entity);

	@Override
	public void save(Trainee entity);


}
