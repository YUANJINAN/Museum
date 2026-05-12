package com.example.museum.dto;

import jakarta.validation.constraints.NotBlank;

public class AdminUserRoleRequest {
    @NotBlank
    private String role;

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
