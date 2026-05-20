package com.exam.model;

import java.util.ArrayList;
import java.util.List;

import com.exam.util.JsonUtil;

public class Exam {
    private long id;
    private long orgId;
    private long createdBy;
    private String title;
    private String description;
    private int timeLimit;
    private String startAt;
    private String endAt;
    private List<Question> questions = new ArrayList<>();
    private List<String> assignedStudentIds = new ArrayList<>();

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getOrgId() {
        return orgId;
    }

    public void setOrgId(long orgId) {
        this.orgId = orgId;
    }

    public long getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(long createdBy) {
        this.createdBy = createdBy;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getTimeLimit() {
        return timeLimit;
    }

    public void setTimeLimit(int timeLimit) {
        this.timeLimit = timeLimit;
    }

    public String getStartAt() {
        return startAt;
    }

    public void setStartAt(String startAt) {
        this.startAt = startAt;
    }

    public String getEndAt() {
        return endAt;
    }

    public void setEndAt(String endAt) {
        this.endAt = endAt;
    }

    public List<Question> getQuestions() {
        return questions;
    }

    public void setQuestions(List<Question> questions) {
        this.questions = questions;
    }

    public List<String> getAssignedStudentIds() {
        return assignedStudentIds;
    }

    public void setAssignedStudentIds(List<String> assignedStudentIds) {
        this.assignedStudentIds = assignedStudentIds;
    }

    public String toJson() {
        return "{"
                + "\"id\":" + JsonUtil.quote(String.valueOf(id)) + ","
                + "\"orgId\":" + JsonUtil.quote(String.valueOf(orgId)) + ","
                + "\"createdBy\":" + JsonUtil.quote(String.valueOf(createdBy)) + ","
                + "\"title\":" + JsonUtil.quote(title) + ","
                + "\"description\":" + JsonUtil.quote(description) + ","
                + "\"timeLimit\":" + timeLimit + ","
                + "\"startAt\":" + JsonUtil.quote(startAt) + ","
                + "\"endAt\":" + JsonUtil.quote(endAt) + ","
                + "\"questions\":" + JsonUtil.array(questions, Question::toJson) + ","
                + "\"assignedStudentIds\":" + JsonUtil.array(assignedStudentIds, JsonUtil::quote)
                + "}";
    }
}
