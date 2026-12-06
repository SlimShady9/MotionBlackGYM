package com.epam.dao.impl.mem;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.HashMap;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import com.epam.dao.TraineeDao;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.storage.UserIdGenerator;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TraineeDaoInMem implements TraineeDao {

	private Map<Integer, Trainee> traineeData;
	private final Map<Integer, Set<Integer>> assignedTrainerIds = new HashMap<>();
	private UserIdGenerator userIdGenerator;


	@Override
	public Optional<Trainee> get(Integer id) {
		log.debug("Getting trainee with id {}", id);
		return Optional.ofNullable(traineeData.get(id));
	}

	@Override
	public Optional<Trainee> findByUsername(String userName) {
		if (userName == null || userName.isBlank()) {
			throw new IllegalArgumentException("Trainee username must not be blank");
		}
		return traineeData.values().stream()
			.filter(trainee -> userName.equals(trainee.getUserName()))
			.findFirst();
	}

	@Override
	public List<Trainee> getAll() {
		log.debug("Getting all trainees");
		return traineeData.values().stream().toList();
	}

	@Override
	public void update(Trainee entity) {
		var id = entity.getUserId();
		log.debug("Updating trainee with id {}", id);
		if (!traineeData.containsKey(id)) {
			log.warn("Cannot update trainee: id {} not found", id);
			throw new EntityNotFoundException(Trainee.class.getName());
		}

		traineeData.replace(id, entity);
	}

	@Override
	public void delete(Trainee entity) {
		var id = entity.getUserId();
		log.debug("Deleting trainee with id {}", id);
		if (traineeData.remove(id) == null) {
			log.warn("Cannot delete trainee: id {} not found", id);
			throw new EntityNotFoundException(Trainee.class.getName());
		}
		assignedTrainerIds.remove(id);
	}

	@Override
	public Set<Integer> getAssignedTrainerIds(Integer traineeId) {
		if (!traineeData.containsKey(traineeId)) {
			throw new EntityNotFoundException(Trainee.class.getName());
		}
		return assignedTrainerIds.getOrDefault(traineeId, Set.of());
	}

	@Override
	public void replaceAssignedTrainers(Integer traineeId, List<Trainer> trainers) {
		if (!traineeData.containsKey(traineeId)) {
			throw new EntityNotFoundException(Trainee.class.getName());
		}
		assignedTrainerIds.put(traineeId,
			trainers.stream().map(Trainer::getUserId).collect(Collectors.toUnmodifiableSet()));
	}

	@Override
	public void save(Trainee entity) {
	    log.debug("Saving trainee");

		if (entity.getUserId() != null) {
			log.warn("Cannot save trainee: id {} is already set", entity.getUserId());
			throw new IllegalArgumentException("Trainee should not contain id for saving");
		}

		var id = userIdGenerator.getNextId();
		entity.setUserId(id);
		log.debug("Saving trainee with id {}", id);
		traineeData.put(id, entity);
	}

	@Autowired
	public void setTraineeData(
	    @Qualifier("traineeData") Map<Integer, Trainee> traineeData
	) {
	    this.traineeData = traineeData;
	}

	@Autowired
	public void setUserGenerator(UserIdGenerator userIdGenerator) {
	    this.userIdGenerator = userIdGenerator;
	}


}
