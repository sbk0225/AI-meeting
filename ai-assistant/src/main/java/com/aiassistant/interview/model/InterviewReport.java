package com.aiassistant.interview.model;

import lombok.Data;

import java.util.List;

@Data
public class InterviewReport {
    private String summary;
    private List<String> strengths;
    private List<String> weaknesses;
    private List<String> suggestions;
    private int overallScore;
}