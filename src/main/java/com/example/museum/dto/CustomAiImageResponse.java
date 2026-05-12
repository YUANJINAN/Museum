package com.example.museum.dto;

public class CustomAiImageResponse {
    private String imageDataUrl;
    private String usedPrompt;
    private String revisedPrompt;
    private String model;
    private String requestId;

    public String getImageDataUrl() {
        return imageDataUrl;
    }

    public void setImageDataUrl(String imageDataUrl) {
        this.imageDataUrl = imageDataUrl;
    }

    public String getUsedPrompt() {
        return usedPrompt;
    }

    public void setUsedPrompt(String usedPrompt) {
        this.usedPrompt = usedPrompt;
    }

    public String getRevisedPrompt() {
        return revisedPrompt;
    }

    public void setRevisedPrompt(String revisedPrompt) {
        this.revisedPrompt = revisedPrompt;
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
