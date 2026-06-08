package com.aiassistant.interview.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@Document(collection = "question_bank")
public class QuestionBank {
    @Id
    private String id;

    private String content;

    private String category;

    private List<String> tags;

    private String position;

    private String difficulty;

    private String expectedAnswer;

    private int usageCount;

    private double avgScore;
}
