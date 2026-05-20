package com.exam.model;

import com.exam.util.JsonUtil;

public class Submission {
    private long id;
    private long examId;
    private long studentId;
    private int score;
    private int totalMarks;
    private int percentage;
    private String resultStatus;
    private String answersDetail;
    private String submittedAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getExamId() {
        return examId;
    }

    public void setExamId(long examId) {
        this.examId = examId;
    }

    public long getStudentId() {
        return studentId;
    }

    public void setStudentId(long studentId) {
        this.studentId = studentId;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public int getTotalMarks() {
        return totalMarks;
    }

    public void setTotalMarks(int totalMarks) {
        this.totalMarks = totalMarks;
    }

    public int getPercentage() {
        return percentage;
    }

    public void setPercentage(int percentage) {
        this.percentage = percentage;
    }

    public String getResultStatus() {
        return resultStatus;
    }

    public void setResultStatus(String resultStatus) {
        this.resultStatus = resultStatus;
    }

    public String getAnswersDetail() {
        return answersDetail;
    }

    public void setAnswersDetail(String answersDetail) {
        this.answersDetail = answersDetail;
    }

    public String getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(String submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String toJson() {
        return "{"
                + "\"id\":" + JsonUtil.quote(String.valueOf(id)) + ","
                + "\"examId\":" + JsonUtil.quote(String.valueOf(examId)) + ","
                + "\"studentId\":" + JsonUtil.quote(String.valueOf(studentId)) + ","
                + "\"score\":" + score + ","
                + "\"totalMarks\":" + totalMarks + ","
                + "\"percentage\":" + percentage + ","
                + "\"resultStatus\":" + JsonUtil.quote(resultStatus) + ","
                + "\"answersDetail\":" + JsonUtil.quote(answersDetail) + ","
                + "\"submittedAt\":" + JsonUtil.quote(submittedAt)
                + "}";
    }
}
