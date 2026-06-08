package com.aiassistant.interview.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@Document(collection = "positions")
public class Position {
    @Id
    private String code;

    private String name;

    private List<String> radarDimensions;

    private List<String> requiredTags;

    private String description;

    private boolean enabled;
}
