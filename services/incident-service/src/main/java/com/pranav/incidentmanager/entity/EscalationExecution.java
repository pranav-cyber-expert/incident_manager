package com.pranav.incidentmanager.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "escalation_executions")
public class EscalationExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private Case incident;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_id", nullable = false)
    private EscalationRule rule;

    @Column(nullable = false)
    private LocalDateTime executedAt;

    public Long getId() { return id; }
    public Case getIncident() { return incident; }
    public void setIncident(Case incident) { this.incident = incident; }
    public EscalationRule getRule() { return rule; }
    public void setRule(EscalationRule rule) { this.rule = rule; }
    public LocalDateTime getExecutedAt() { return executedAt; }
    public void setExecutedAt(LocalDateTime executedAt) { this.executedAt = executedAt; }
}
