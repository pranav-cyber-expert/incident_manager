package com.pranav.incidentmanager.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "sla_policies", uniqueConstraints = @UniqueConstraint(columnNames = "severity"))
public class SlaPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true)
    private CaseSeverity severity;

    @Column(nullable = false)
    private Integer targetMinutes;

    @Column(nullable = false)
    private Integer acknowledgementTargetMinutes;

    @Column(nullable = false)
    private Integer warningThresholdPercent;

    @Column(nullable = false)
    private boolean active = true;

    private String description;

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public CaseSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(CaseSeverity severity) {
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
