package com.aiassistant.interview.model;

import lombok.Data;

import java.util.List;

@Data
public class ResumeParsedData {
    private String summary;

    private List<String> skills;

    private List<ProjectExperience> projects;

    private List<WorkExperience> workHistory;

    private String education;

    private int yearsOfExperience;
}
