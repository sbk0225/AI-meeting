package com.aiassistant.interview.repository;

import com.aiassistant.interview.model.Position;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PositionRepository extends MongoRepository<Position, String> {

    List<Position> findByEnabledTrue();

    Optional<Position> findByCode(String code);

    Optional<Position> findByName(String name);

    boolean existsByCode(String code);
}
