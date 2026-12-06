package com.epam.dao.impl.mem;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import com.epam.dao.TrainerDao;
import com.epam.domain.Trainer;

import com.epam.domain.exeception.EntityNotFoundException;

import com.epam.storage.UserIdGenerator;

import lombok.extern.slf4j.Slf4j;


@Slf4j
public class TrainerDaoInMem implements TrainerDao {

    private Map<Integer, Trainer> trainerData;

    private UserIdGenerator userIdGenerator;

	@Override
	public Optional<Trainer> get(Integer id) {
	    log.debug("Getting trainer with id {}", id);
		return Optional.ofNullable(trainerData.get(id));
	}

	@Override
	public Optional<Trainer> findByUsername(String userName) {
		if (userName == null || userName.isBlank()) {
			throw new IllegalArgumentException("Trainer username must not be blank");
		}
		return trainerData.values().stream()
			.filter(trainer -> userName.equals(trainer.getUserName()))
			.findFirst();
	}

	@Override
	public List<Trainer> getAll() {
	    log.debug("Getting all trainers");
		return trainerData.values().stream().toList();
	}

	@Override
	public void update(Trainer entity) {
	    log.debug("Updating trainer with id {}", entity.getUserId());
	    var hasTrainer = get(entity.getUserId());

		if (hasTrainer.isEmpty()) {
			log.warn("Cannot update trainer: id {} not found", entity.getUserId());
			throw new EntityNotFoundException(Trainer.class.getName());
		};

		var trainer = hasTrainer.get();

		trainerData.replace(trainer.getUserId(), entity);
	}

	@Override
	public void delete(Trainer entity) {
	    log.debug("Deleting trainer with id {}", entity.getUserId());
         var optTrainer = get(entity.getUserId());

        if (optTrainer.isEmpty()) {
            log.warn("Cannot delete trainer: id {} not found", entity.getUserId());
            throw new EntityNotFoundException(Trainer.class.getName());
        };

        var trainer = optTrainer.get();

        trainerData.remove(trainer.getUserId());

	}

	@Override
	public void save(Trainer entity) {
	    log.debug("Saving trainer");

		if (entity.getUserId() != null) {
            log.warn("Cannot save trainer: id {} is already set", entity.getUserId());
    		throw new IllegalArgumentException("Trainer should not contain id for saving");
		}
		entity.setUserId(userIdGenerator.getNextId());

		trainerData.put(entity.getUserId(), entity);
	}

	@Autowired
	public void setTrainerData(
	    @Qualifier("trainerData") Map<Integer, Trainer> trainerData
	) {
	    this.trainerData = trainerData;
	}

	@Autowired
	public void setUserIdGenerator(UserIdGenerator userIdGenerator) {
	    this.userIdGenerator = userIdGenerator;
	}


}
