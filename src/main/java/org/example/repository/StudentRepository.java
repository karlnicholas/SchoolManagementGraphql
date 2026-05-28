package org.example.repository;

import org.example.model.Student;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

import java.util.Collection;

public interface StudentRepository extends ReactiveCrudRepository<Student, Long> {
  Flux<Student> findAllBySchoolIdIn(Collection<Long> schoolIds);
}
