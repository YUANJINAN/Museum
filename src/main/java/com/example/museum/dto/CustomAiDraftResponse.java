package com.example.museum.dto;

import java.util.List;

public class CustomAiDraftResponse {
    private String titleSuggestion;
    private String sellingCopy;
    private String designPrompt;
    private String craftPrompt;
    private String packagingSuggestion;
    private List<String> keywords;
    private String model;
    private String requestId;

    public String getTitleSuggestion() {
        return titleSuggestion;
    }

    public void setTitleSuggestion(String titleSuggestion) {
        this.titleSuggestion = titleSuggestion;
    }

    public String getSellingCopy() {
        return sellingCopy;
    }

    public void setSellingCopy(String sellingCopy) {
        this.sellingCopy = sellingCopy;
    }

    public String getDesignPrompt() {
        return designPrompt;
    }

    public void setDesignPrompt(String designPrompt) {
        this.designPrompt = designPrompt;
    }

    public String getCraftPrompt() {
        return craftPrompt;
    }

    public void setCraftPrompt(String craftPrompt) {
        this.craftPrompt = craftPrompt;
    }

    public String getPackagingSuggestion() {
        return packagingSuggestion;
    }

    public void setPackagingSuggestion(String packagingSuggestion) {
        this.packagingSuggestion = packagingSuggestion;
    }

    public List<String> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<String> keywords) {
        this.keywords = keywords;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }
}
