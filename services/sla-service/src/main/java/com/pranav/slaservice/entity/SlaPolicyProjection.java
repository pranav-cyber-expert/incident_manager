package com.pranav.slaservice.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "sla_policy_projections")
public class SlaPolicyProjection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String severity;

    @Column(nullable = false)
    private Integer targetMinutes;

    @Column(nullable = false)
    private Integer warningThresholdPercent;

    @Column(nullable = false)
    private boolean active;

    private String description;

    public Long getId() { return id; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public Integer getTargetMinutes() { return targetMinutes; }
    public void setTargetMinutes(Integer targetMinutes) { this.targetMinutes = targetMinutes; }
    public Integer getWarningThresholdPercent() { return warningThresholdPercent; }
    public void setWarningThresholdPercent(Integer warningThresholdPercent) { this.warningThresholdPercent = warningThresholdPercent; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
