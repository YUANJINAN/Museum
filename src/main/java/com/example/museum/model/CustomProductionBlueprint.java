package com.example.museum.model;

import java.util.List;

public class CustomProductionBlueprint {
    private String craftCode;
    private String craftName;
    private String summary;
    private List<String> steps;
    private String deliverable;
    private String trainingValue;

    public String getCraftCode() {
        return craftCode;
    }

    public void setCraftCode(String craftCode) {
        this.craftCode = craftCode;
    }

    public String getCraftName() {
        return craftName;
    }

    public void setCraftName(String craftName) {
        this.craftName = craftName;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public List<String> getSteps() {
        return steps;
    }

    public void setSteps(List<String> steps) {
        this.steps = steps;
    }

    public String getDeliverable() {
        return deliverable;
    }

    public void setDeliverable(String deliverable) {
        this.deliverable = deliverable;
    }

    public String getTrainingValue() {
        return trainingValue;
    }

    public void setTrainingValue(String trainingValue) {
        this.trainingValue = trainingValue;
    }
}
