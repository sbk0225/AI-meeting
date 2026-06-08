package com.aiassistant.interview.repository;

import com.aiassistant.interview.model.QuestionBank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

public interface QuestionBankRepository extends MongoRepository<QuestionBank, String> {

    List<QuestionBank> findByPosition(String position);

    List<QuestionBank> findByPositionAndDifficulty(String position, String difficulty);

    @Query("{ 'tags': { $in: ?0 }, 'position': ?1 }")
    List<QuestionBank> findByTagsInAndPosition(List<String> tags, String position);

    @Query("{ 'position': ?0, 'difficulty': ?1 }")
    List<QuestionBank> findCandidates(String position, String difficulty);

    Page<QuestionBank> findByPosition(String position, Pageable pageable);

    List<QuestionBank> findByCategory(String category);
}
