package com.aiassistant.interview.repository;

import com.aiassistant.interview.model.Resume;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends MongoRepository<Resume, String> {

    List<Resume> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Resume> findByIdAndUserId(String id, Long userId);

    void deleteByIdAndUserId(String id, Long userId);

    long countByUserId(Long userId);
}
