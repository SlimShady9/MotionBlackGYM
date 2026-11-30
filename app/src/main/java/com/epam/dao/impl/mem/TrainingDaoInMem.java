package com.epam.dao.impl.mem;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import com.epam.dao.TrainingDao;
import com.epam.domain.Training;
import com.epam.domain.exeception.AlreadyExistsException;
import com.epam.domain.exeception.EntityNotFoundException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TrainingDaoInMem implements TrainingDao {

	private Map<Integer, Training> trainingData;

	@Override
	public Optional<Training> get(Integer id) {
		log.debug("Getting training with id {}", id);
		return Optional.ofNullable(trainingData.get(id));
	}

	@Override
	public List<Training> getAll() {
		log.debug("Getting all trainings");
		return trainingData.values().stream().toList();
	}

	@Override
	public void update(Training entity) {
		var id = entity.getTrainingId();
		log.debug("Updating training with id {}", id);
		if (!trainingData.containsKey(id)) {
			log.warn("Cannot update training: id {} not found", id);
			throw new EntityNotFoundException(Training.class.getName());
		}

		trainingData.replace(id, entity);
	}

	@Override
	public void delete(Training entity) {
		var id = entity.getTrainingId();
		log.debug("Deleting training with id {}", id);
		if (trainingData.remove(id) == null) {
			log.warn("Cannot delete training: id {} not found", id);
			throw new EntityNotFoundException(Training.class.getName());
		}
	}

	@Override
	public void save(Training entity) {
		var id = entity.getTrainingId();
		log.debug("Saving training with id {}", id);
		if (id == null) {
			log.warn("Cannot save training: id is missing");
			throw new IllegalArgumentException("Training does not have id to store");
		}
		if (trainingData.containsKey(id)) {
			log.warn("Cannot save training: id {} already exists", id);
			throw new AlreadyExistsException(Training.class.getName(), id.toString());
		}

		trainingData.put(id, entity);
	}

	@Autowired
	public void setTrainingData(
	    @Qualifier("trainingData") Map<Integer, Training> trainingData
	) {
	    this.trainingData = trainingData;
	}


}
