package com.aiassistant.interview.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InterviewRound {
    private int roundNumber;

    private String questionId;

    private String question;

    private String category;

    private String difficulty;

    private String userAnswer;

    private String aiEvaluation;

    private int score;

    private boolean hasFollowUp;

    private String followUpQuestion;

    private String followUpAnswer;

    private String followUpEvaluation;

    private int followUpScore;

    private LocalDateTime answeredAt;
}
