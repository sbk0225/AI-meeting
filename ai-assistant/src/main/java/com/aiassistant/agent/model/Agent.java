package com.aiassistant.agent.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@Document(collection = "agents")
@CompoundIndex(name = "idx_name_category", def = "{'name': 1, 'category': 1}", unique = true)
public class Agent {

    @Id
    private String id;

    private String name;
    private String description;
    private String avatarUrl;
    private String category;
    private String personality;
    private List<String> capabilities;
    private String model; // glm-5.1 (default for role-play)
    private String systemPrompt;
    private boolean enabled = true;
}