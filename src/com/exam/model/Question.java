package com.exam.model;

import com.exam.util.JsonUtil;

public class Question {
    private long id;
    private String questionText;
    private String[] options;
    private int correctOption;
    private int marks;
    private int displayOrder;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public String[] getOptions() {
        return options;
    }

    public void setOptions(String[] options) {
        this.options = options;
    }

    public int getCorrectOption() {
        return correctOption;
    }

    public void setCorrectOption(int correctOption) {
        this.correctOption = correctOption;
    }

    public int getMarks() {
        return marks;
    }

    public void setMarks(int marks) {
        this.marks = marks;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public String toJson() {
        return "{"
                + "\"id\":" + JsonUtil.quote(String.valueOf(id)) + ","
                + "\"questionText\":" + JsonUtil.quote(questionText) + ","
                + "\"options\":["
                + JsonUtil.quote(options[0]) + ","
                + JsonUtil.quote(options[1]) + ","
                + JsonUtil.quote(options[2]) + ","
                + JsonUtil.quote(options[3]) + "],"
                + "\"correctOption\":" + correctOption + ","
                + "\"marks\":" + marks
                + "}";
    }
}
