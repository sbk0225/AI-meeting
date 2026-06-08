package com.aiassistant.interview.model;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class InterviewResult {
    private Map<String, Integer> radarChart;

    private String overallEvaluation;

    private List<String> highlights;

    private List<String> weaknesses;

    private List<String> nextSteps;

    private String improvementPlan;

    private int totalScore;

    private String level;
}
