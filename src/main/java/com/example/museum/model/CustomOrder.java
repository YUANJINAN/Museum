package com.example.museum.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class CustomOrder {
    private Long id;
    private String orderNo;
    private Long userId;
    private Long templateId;
    private String templateName;
    private Long categoryId;
    private String categoryCode;
    private String categoryName;
    private String customTitle;
    private String culturalIdea;
    private String culturalElements;
    private String assetDescription;
    private String colorScheme;
    private String sizeNote;
    private BigDecimal budget;
    private BigDecimal estimatedPrice;
    private Integer quantity;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private Long inheritorUserId;
    private String inheritorName;
    private Long artisanUserId;
    private String artisanName;
    private String matchingNote;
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
    private String currentStageName;
    private String currentStageDeliverable;
    private String modularSummary;
    private List<String> productionModules;
    private List<CustomWorkflowStage> executionStages;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getTemplateId() {
        return templateId;
    }

    public void setTemplateId(Long templateId) {
        this.templateId = templateId;
    }

    public String getTemplateName() {
        return templateName;
    }

    public void setTemplateName(String templateName) {
        this.templateName = templateName;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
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

    public BigDecimal getEstimatedPrice() {
        return estimatedPrice;
    }

    public void setEstimatedPrice(BigDecimal estimatedPrice) {
        this.estimatedPrice = estimatedPrice;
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

    public Long getInheritorUserId() {
        return inheritorUserId;
    }

    public void setInheritorUserId(Long inheritorUserId) {
        this.inheritorUserId = inheritorUserId;
    }

    public String getInheritorName() {
        return inheritorName;
    }

    public void setInheritorName(String inheritorName) {
        this.inheritorName = inheritorName;
    }

    public Long getArtisanUserId() {
        return artisanUserId;
    }

    public void setArtisanUserId(Long artisanUserId) {
        this.artisanUserId = artisanUserId;
    }

    public String getArtisanName() {
        return artisanName;
    }

    public void setArtisanName(String artisanName) {
        this.artisanName = artisanName;
    }

    public String getMatchingNote() {
        return matchingNote;
    }

    public void setMatchingNote(String matchingNote) {
        this.matchingNote = matchingNote;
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

    public String getCurrentStageName() {
        return currentStageName;
    }

    public void setCurrentStageName(String currentStageName) {
        this.currentStageName = currentStageName;
    }

    public String getCurrentStageDeliverable() {
        return currentStageDeliverable;
    }

    public void setCurrentStageDeliverable(String currentStageDeliverable) {
        this.currentStageDeliverable = currentStageDeliverable;
    }

    public String getModularSummary() {
        return modularSummary;
    }

    public void setModularSummary(String modularSummary) {
        this.modularSummary = modularSummary;
    }

    public List<String> getProductionModules() {
        return productionModules;
    }

    public void setProductionModules(List<String> productionModules) {
        this.productionModules = productionModules;
    }

    public List<CustomWorkflowStage> getExecutionStages() {
        return executionStages;
    }

    public void setExecutionStages(List<CustomWorkflowStage> executionStages) {
        this.executionStages = executionStages;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
