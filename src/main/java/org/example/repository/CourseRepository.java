package org.example.repository;

import org.example.model.Course;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

import java.util.Collection;

public interface CourseRepository extends ReactiveCrudRepository<Course, Long> {
  Flux<Course> findAllBySchoolIdIn(Collection<Long> schoolIds);
  Flux<Course> findAllByInstructorIdIn(Collection<Long> instructorIds);
}
