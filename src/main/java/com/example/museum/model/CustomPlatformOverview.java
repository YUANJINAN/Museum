package com.example.museum.model;

import java.util.List;

public class CustomPlatformOverview {
    private List<CustomPlatformCard> capabilityCards;
    private List<CustomWorkflowStage> aiPipeline;
    private List<CustomWorkflowStage> servicePipeline;
    private List<CustomProductionBlueprint> moduleBlueprints;

    public List<CustomPlatformCard> getCapabilityCards() {
        return capabilityCards;
    }

    public void setCapabilityCards(List<CustomPlatformCard> capabilityCards) {
        this.capabilityCards = capabilityCards;
    }

    public List<CustomWorkflowStage> getAiPipeline() {
        return aiPipeline;
    }

    public void setAiPipeline(List<CustomWorkflowStage> aiPipeline) {
        this.aiPipeline = aiPipeline;
    }

    public List<CustomWorkflowStage> getServicePipeline() {
        return servicePipeline;
    }

    public void setServicePipeline(List<CustomWorkflowStage> servicePipeline) {
        this.servicePipeline = servicePipeline;
    }

    public List<CustomProductionBlueprint> getModuleBlueprints() {
        return moduleBlueprints;
    }

    public void setModuleBlueprints(List<CustomProductionBlueprint> moduleBlueprints) {
        this.moduleBlueprints = moduleBlueprints;
    }
}
