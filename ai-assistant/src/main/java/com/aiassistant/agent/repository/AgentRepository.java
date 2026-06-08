package com.aiassistant.agent.repository;

import com.aiassistant.agent.model.Agent;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AgentRepository extends MongoRepository<Agent, String> {

    List<Agent> findByCategory(String category);

    List<Agent> findByEnabledTrue();

    List<Agent> findByCapabilitiesContaining(String capability);
}