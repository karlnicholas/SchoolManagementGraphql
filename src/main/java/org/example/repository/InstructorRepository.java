package org.example.repository;

import org.example.model.Instructor;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

import java.util.Collection;

public interface InstructorRepository extends ReactiveCrudRepository<Instructor, Long> {
  Flux<Instructor> findAllBySchoolIdIn(Collection<Long> schoolIds);
}
