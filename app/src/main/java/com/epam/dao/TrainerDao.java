package com.epam.dao;

import java.util.List;
import java.util.Optional;

import com.epam.domain.Trainer;

public interface TrainerDao extends Dao<Trainer> {


	@Override
	public Optional<Trainer> get(Integer id);

	@Override
	public List<Trainer> getAll() ;

	@Override
	public void update(Trainer entity);

	@Override
	public void delete(Trainer entity);

	@Override
	public void save(Trainer entity);


}
