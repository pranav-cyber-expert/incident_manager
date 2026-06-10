package com.pranav.incidentmanager.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "case_rca")
public class CaseRca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false, unique = true)
    private Case incident;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RcaStatus status;

    @Column(length = 4000)
    private String interimSummary;

    @Column(length = 4000)
    private String finalSummary;

    private String owner;

    private LocalDateTime interimUpdatedAt;

    private LocalDateTime finalUpdatedAt;

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public Case getIncident() {
        return incident;
    }

    public void setIncident(Case incident) {
        this.incident = incident;
    }

    public RcaStatus getStatus() {
        return status;
    }

    public void setStatus(RcaStatus status) {
        this.status = status;
    }

    public String getInterimSummary() {
        return interimSummary;
    }

    public void setInterimSummary(String interimSummary) {
        this.interimSummary = interimSummary;
    }

    public String getFinalSummary() {
        return finalSummary;
    }

    public void setFinalSummary(String finalSummary) {
        this.finalSummary = finalSummary;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public LocalDateTime getInterimUpdatedAt() {
        return interimUpdatedAt;
    }

    public void setInterimUpdatedAt(LocalDateTime interimUpdatedAt) {
        this.interimUpdatedAt = interimUpdatedAt;
    }

    public LocalDateTime getFinalUpdatedAt() {
        return finalUpdatedAt;
    }

    public void setFinalUpdatedAt(LocalDateTime finalUpdatedAt) {
        this.finalUpdatedAt = finalUpdatedAt;
    }
}
