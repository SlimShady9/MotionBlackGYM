package com.epam.dao.impl.mem;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import com.epam.dao.TrainingDao;
import com.epam.domain.Training;
import com.epam.domain.TrainingType;
import com.epam.domain.User;
import com.epam.domain.exeception.EntityNotFoundException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TrainingDaoInMem implements TrainingDao {

	private Map<Integer, Training> trainingData;
	private int nextTrainingId = 1;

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
	public List<Training> findForTrainee(Integer traineeId, Date from, Date to, String trainerName, TrainingType type) {
		return trainingData.values().stream()
			.filter(training -> training.getTrainees().stream()
				.anyMatch(trainee -> Objects.equals(trainee.getUserId(), traineeId)))
			.filter(training -> inDateRange(training.getDate(), from, to))
			.filter(training -> matchesName(training.getTrainer(), trainerName))
			.filter(training -> type == null || training.getTrainingType() == type)
			.toList();
	}

	@Override
	public List<Training> findForTrainer(Integer trainerId, Date from, Date to, String traineeName) {
		return trainingData.values().stream()
			.filter(training -> Objects.equals(training.getTrainer().getUserId(), trainerId))
			.filter(training -> inDateRange(training.getDate(), from, to))
			.filter(training -> traineeName == null || training.getTrainees().stream()
				.anyMatch(trainee -> matchesName(trainee, traineeName)))
			.toList();
	}

	private static boolean inDateRange(Date date, Date from, Date to) {
		return (from == null || !date.before(from)) && (to == null || !date.after(to));
	}

	private static boolean matchesName(User user, String name) {
		if (name == null) {
			return true;
		}
		var query = name.toLowerCase(Locale.ROOT);
		return user.getFirstName() != null && user.getFirstName().toLowerCase(Locale.ROOT).contains(query)
			|| user.getLastName() != null && user.getLastName().toLowerCase(Locale.ROOT).contains(query);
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
		if (entity.getTrainingId() != null) {
			throw new IllegalArgumentException("Training should not contain id for saving");
		}
		synchronized (trainingData) {
			var lastStoredId = trainingData.keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
			var id = Math.max(nextTrainingId, Math.addExact(lastStoredId, 1));
			nextTrainingId = Math.incrementExact(id);
			entity.setTrainingId(id);
			log.debug("Saving training with generated id {}", id);
			trainingData.put(id, entity);
		}
	}

	@Autowired
	public void setTrainingData(
	    @Qualifier("trainingData") Map<Integer, Training> trainingData
	) {
	    this.trainingData = trainingData;
	}


}
