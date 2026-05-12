package com.example.museum.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class CustomProductTemplate {
    private Long id;
    private Long categoryId;
    private String categoryCode;
    private String categoryName;
    private String name;
    private String description;
    private String imageUrl;
    private BigDecimal basePrice;
    private String materialGuide;
    private String resourceSummary;
    private String aiSummary;
    private String platformSummary;
    private String modularSummary;
    private List<String> batchCapabilities;
    private List<String> productionModules;
    private Integer status;
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public String getMaterialGuide() {
        return materialGuide;
    }

    public void setMaterialGuide(String materialGuide) {
        this.materialGuide = materialGuide;
    }

    public String getResourceSummary() {
        return resourceSummary;
    }

    public void setResourceSummary(String resourceSummary) {
        this.resourceSummary = resourceSummary;
    }

    public String getAiSummary() {
        return aiSummary;
    }

    public void setAiSummary(String aiSummary) {
        this.aiSummary = aiSummary;
    }

    public String getPlatformSummary() {
        return platformSummary;
    }

    public void setPlatformSummary(String platformSummary) {
        this.platformSummary = platformSummary;
    }

    public String getModularSummary() {
        return modularSummary;
    }

    public void setModularSummary(String modularSummary) {
        this.modularSummary = modularSummary;
    }

    public List<String> getBatchCapabilities() {
        return batchCapabilities;
    }

    public void setBatchCapabilities(List<String> batchCapabilities) {
        this.batchCapabilities = batchCapabilities;
    }

    public List<String> getProductionModules() {
        return productionModules;
    }

    public void setProductionModules(List<String> productionModules) {
        this.productionModules = productionModules;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
