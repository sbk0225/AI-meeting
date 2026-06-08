package com.aiassistant.interview.model;

import lombok.Data;

@Data
public class InterviewQuestion {
    private String questionId;
    private String content;
    private String category;
    private String userAnswer;
    private Integer score;
    private String evaluation;
    private Integer durationSeconds;
}