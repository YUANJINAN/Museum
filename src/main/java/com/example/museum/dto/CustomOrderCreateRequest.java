package com.example.museum.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public class CustomOrderCreateRequest {
    @NotNull
    private Long templateId;
    @NotBlank
    private String customTitle;
    @NotBlank
    private String culturalIdea;
    @NotBlank
    private String culturalElements;
    @NotBlank
    private String assetDescription;
    private String colorScheme;
    private String sizeNote;
    @DecimalMin(value = "0.0", inclusive = false)
    private BigDecimal budget;
    private Integer quantity;
    @NotBlank
    private String receiverName;
    @NotBlank
    private String receiverPhone;
    @NotBlank
    private String receiverAddress;
    private String aiTitleSuggestion;
    private String aiSellingCopy;
    private String aiDesignPrompt;
    private String aiCraftPrompt;
    private String aiPackagingSuggestion;
    private List<String> aiKeywords;
    private String aiModel;
    private String aiRequestId;
    private String aiImagePrompt;
    private String aiImageRevisedPrompt;
    private String aiImageDataUrl;
    private String aiImageModel;
    private String aiImageRequestId;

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

    public BigDecimal getBudget() {
        return budget;
    }

    public void setBudget(BigDecimal budget) {
        this.budget = budget;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    public String getReceiverPhone() {
        return receiverPhone;
    }

    public void setReceiverPhone(String receiverPhone) {
        this.receiverPhone = receiverPhone;
    }

    public String getReceiverAddress() {
        return receiverAddress;
    }

    public void setReceiverAddress(String receiverAddress) {
        this.receiverAddress = receiverAddress;
    }

    public String getAiTitleSuggestion() {
        return aiTitleSuggestion;
    }

    public void setAiTitleSuggestion(String aiTitleSuggestion) {
        this.aiTitleSuggestion = aiTitleSuggestion;
    }

    public String getAiSellingCopy() {
        return aiSellingCopy;
    }

    public void setAiSellingCopy(String aiSellingCopy) {
        this.aiSellingCopy = aiSellingCopy;
    }

    public String getAiDesignPrompt() {
        return aiDesignPrompt;
    }

    public void setAiDesignPrompt(String aiDesignPrompt) {
        this.aiDesignPrompt = aiDesignPrompt;
    }

    public String getAiCraftPrompt() {
        return aiCraftPrompt;
    }

    public void setAiCraftPrompt(String aiCraftPrompt) {
        this.aiCraftPrompt = aiCraftPrompt;
    }

    public String getAiPackagingSuggestion() {
        return aiPackagingSuggestion;
    }

    public void setAiPackagingSuggestion(String aiPackagingSuggestion) {
        this.aiPackagingSuggestion = aiPackagingSuggestion;
    }

    public List<String> getAiKeywords() {
        return aiKeywords;
    }

    public void setAiKeywords(List<String> aiKeywords) {
        this.aiKeywords = aiKeywords;
    }

    public String getAiModel() {
        return aiModel;
    }

    public void setAiModel(String aiModel) {
        this.aiModel = aiModel;
    }

    public String getAiRequestId() {
        return aiRequestId;
    }

    public void setAiRequestId(String aiRequestId) {
        this.aiRequestId = aiRequestId;
    }

    public String getAiImagePrompt() {
        return aiImagePrompt;
    }

    public void setAiImagePrompt(String aiImagePrompt) {
        this.aiImagePrompt = aiImagePrompt;
    }

    public String getAiImageRevisedPrompt() {
        return aiImageRevisedPrompt;
    }

    public void setAiImageRevisedPrompt(String aiImageRevisedPrompt) {
        this.aiImageRevisedPrompt = aiImageRevisedPrompt;
    }

    public String getAiImageDataUrl() {
        return aiImageDataUrl;
    }

    public void setAiImageDataUrl(String aiImageDataUrl) {
        this.aiImageDataUrl = aiImageDataUrl;
    }

    public String getAiImageModel() {
        return aiImageModel;
    }

    public void setAiImageModel(String aiImageModel) {
        this.aiImageModel = aiImageModel;
    }

    public String getAiImageRequestId() {
        return aiImageRequestId;
    }

    public void setAiImageRequestId(String aiImageRequestId) {
        this.aiImageRequestId = aiImageRequestId;
    }
}
