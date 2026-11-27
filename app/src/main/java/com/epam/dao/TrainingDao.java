package com.epam.dao;

import java.util.List;
import java.util.Optional;

import com.epam.domain.Training;

public interface TrainingDao extends Dao<Training> {



	@Override
	public Optional<Training> get(Integer id);

	@Override
	public List<Training> getAll();

	@Override
	public void update(Training entity);

	@Override
	public void delete(Training entity);

	@Override
	public void save(Training entity);


}
