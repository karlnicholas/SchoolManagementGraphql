package org.example.repository;

import org.example.model.*;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import java.util.Collection;

public interface SchoolRepository extends ReactiveCrudRepository<School, Long> {}

