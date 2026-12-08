insert into TrainingTypeEntity (trainingid, name)
select seed.trainingid, seed.name
from (values (1, 'WEIGHTS'), (2, 'AREOBICS'), (3, 'YOGA')) as seed(trainingid, name)
where not exists (
    select 1 from TrainingTypeEntity existing where existing.name = seed.name
);
