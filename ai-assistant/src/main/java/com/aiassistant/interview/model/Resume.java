package com.aiassistant.interview.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Document(collection = "resumes")
public class Resume {
    @Id
    private String id;

    private Long userId;

    private String fileName;

    private String fileType;

    private String rawText;

    private ResumeParsedData parsed;

    private LocalDateTime createdAt;

    public Resume() {
        this.createdAt = LocalDateTime.now();
    }
}
