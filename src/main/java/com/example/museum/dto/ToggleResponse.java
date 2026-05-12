package com.example.museum.dto;

public class ToggleResponse {
    private boolean active;
    private int count;

    public ToggleResponse() {
    }

    public ToggleResponse(boolean active, int count) {
        this.active = active;
        this.count = count;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }
}
