package com.pranav.incidentmanager.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "escalation_rules")
public class EscalationRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CaseSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EscalationTriggerType triggerType;

    @Column(nullable = false)
    private String recipient;

    @Column(nullable = false)
    private boolean active = true;

    private String description;

    public Long getId() { return id; }
    public Long getVersion() { return version; }
    public CaseSeverity getSeverity() { return severity; }
    public void setSeverity(CaseSeverity severity) { this.severity = severity; }
    public EscalationTriggerType getTriggerType() { return triggerType; }
    public void setTriggerType(EscalationTriggerType triggerType) { this.triggerType = triggerType; }
    public String getRecipient() { return recipient; }
    public void setRecipient(String recipient) { this.recipient = recipient; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
