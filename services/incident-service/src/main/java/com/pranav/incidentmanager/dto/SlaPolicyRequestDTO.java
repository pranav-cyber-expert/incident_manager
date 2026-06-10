package com.pranav.incidentmanager.dto;

public class SlaPolicyRequestDTO {

    private String severity;
    private Integer targetMinutes;
    private Integer acknowledgementTargetMinutes;
    private Integer warningThresholdPercent;
    private boolean active = true;
    private String description;

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public Integer getTargetMinutes() {
        return targetMinutes;
    }

    public void setTargetMinutes(Integer targetMinutes) {
        this.targetMinutes = targetMinutes;
    }

    public Integer getAcknowledgementTargetMinutes() {
        return acknowledgementTargetMinutes;
    }

    public void setAcknowledgementTargetMinutes(Integer acknowledgementTargetMinutes) {
        this.acknowledgementTargetMinutes = acknowledgementTargetMinutes;
    }

    public Integer getWarningThresholdPercent() {
        return warningThresholdPercent;
    }

    public void setWarningThresholdPercent(Integer warningThresholdPercent) {
        this.warningThresholdPercent = warningThresholdPercent;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
