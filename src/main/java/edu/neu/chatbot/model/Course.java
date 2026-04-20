package edu.neu.chatbot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class Course {
    public String code;
    public String title;
    public int credits;
    public String description;
    public List<String> prerequisites;
    public String instructor;
    public String schedule;
    public String examDate;
    public List<String> terms;
    public Map<String, String> faq;

    public Course() {}
}
