package com.example.museum.dto;

import jakarta.validation.constraints.NotNull;

public class CustomAiImageRequest {
    @NotNull(message = "templateId required")
    private Long templateId;
    private String customTitle;
    private String culturalIdea;
    private String culturalElements;
    private String assetDescription;
    private String colorScheme;
    private String sizeNote;
    private String prompt;

    public Long getTemplateId() {
        return templateId;
    }

    public void setTemplateId(Long templateId) {
        this.templateId = templateId;
    }

    public String getCustomTitle() {
        return customTitle;
    }

    public void setCustomTitle(String customTitle) {
        this.customTitle = customTitle;
    }

    public String getCulturalIdea() {
        return culturalIdea;
    }

    public void setCulturalIdea(String culturalIdea) {
        this.culturalIdea = culturalIdea;
    }

    public String getCulturalElements() {
        return culturalElements;
    }

    public void setCulturalElements(String culturalElements) {
        this.culturalElements = culturalElements;
    }

    public String getAssetDescription() {
        return assetDescription;
    }

    public void setAssetDescription(String assetDescription) {
        this.assetDescription = assetDescription;
    }

    public String getColorScheme() {
        return colorScheme;
    }

    public void setColorScheme(String colorScheme) {
        this.colorScheme = colorScheme;
    }

    public String getSizeNote() {
        return sizeNote;
    }

    public void setSizeNote(String sizeNote) {
        this.sizeNote = sizeNote;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }
}
