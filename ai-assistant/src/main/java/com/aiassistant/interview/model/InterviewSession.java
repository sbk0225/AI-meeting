package com.aiassistant.interview.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "interviews")
public class InterviewSession {

    @Id
    private String id;

    @Indexed
    private Long userId;

    private String resumeId;

    private String jobPosition;

    @Indexed
    private String status = "pending";

    private List<InterviewRound> rounds = new ArrayList<>();

    private int currentRound = 0;

    private String difficulty = "junior";

    private InterviewResult result;

    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    private LocalDateTime updatedAt = LocalDateTime.now();

    private LocalDateTime createdAt = LocalDateTime.now();

    @Version
    private Long version;
}
