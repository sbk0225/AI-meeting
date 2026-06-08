package com.aiassistant.interview.repository;

import com.aiassistant.interview.model.InterviewSession;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface InterviewSessionRepository extends MongoRepository<InterviewSession, String> {

    Optional<InterviewSession> findByIdAndUserId(String id, Long userId);

    void deleteByIdAndUserId(String id, Long userId);
}
