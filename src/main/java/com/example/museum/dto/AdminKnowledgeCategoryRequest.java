package com.example.museum.dto;

import jakarta.validation.constraints.NotBlank;

public class AdminKnowledgeCategoryRequest {
    @NotBlank
    private String code;
    @NotBlank
    private String name;
    private Integer sortOrder;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
