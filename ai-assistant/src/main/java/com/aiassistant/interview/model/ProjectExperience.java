package com.aiassistant.interview.model;

import lombok.Data;

import java.util.List;

@Data
public class ProjectExperience {
    private String name;

    private String role;

    private String description;

    private List<String> techStack;

    private List<String> highlights;
}
