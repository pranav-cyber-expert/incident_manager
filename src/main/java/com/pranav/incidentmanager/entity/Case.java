package com.pranav.incidentmanager.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "cases")
public class Case {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    private String title;

    private String description;

    @Enumerated(EnumType.STRING)
    private CaseStatus status;

    @Enumerated(EnumType.STRING)
    private CaseSeverity severity;

    private LocalDateTime createdAt;

    private LocalDateTime acknowledgedAt;

    private LocalDateTime resolvedAt;

    private LocalDateTime closedAt;

    private LocalDateTime slaPausedAt;

    private Long totalPausedMinutes;

    private String slaPauseReason;

    private Boolean majorIncident;

    private LocalDateTime majorIncidentDeclaredAt;

    private Integer slaTargetMinutes;

    private LocalDateTime slaDueAt;

    @Enumerated(EnumType.STRING)
    private SlaStatus slaStatus;

    @ManyToOne
    @JoinColumn(name = "assignment_group_id")
    private Team assignmentGroup;

    @ManyToOne
    @JoinColumn(name = "assignee_id")
    private User assignee;

    public Case() {
    }

    public Case(Long id,
                String title,
                String description,
                CaseSeverity severity,
                CaseStatus status,
                Team assignmentGroup) {

        this.id = id;
        this.title = title;
        this.description = description;
        this.severity = severity;
        this.status = status;
        this.assignmentGroup = assignmentGroup;
    }

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public CaseStatus getStatus() {
        return status;
    }

    public CaseSeverity getSeverity() {
        return severity;
    }

    public Team getAssignmentGroup() {
        return assignmentGroup;
    }

    public User getAssignee() {
        return assignee;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public LocalDateTime getSlaPausedAt() {
        return slaPausedAt;
    }

    public Long getTotalPausedMinutes() {
        return totalPausedMinutes;
    }

    public String getSlaPauseReason() {
        return slaPauseReason;
    }

    public Boolean getMajorIncident() {
        return majorIncident;
    }

    public LocalDateTime getMajorIncidentDeclaredAt() {
        return majorIncidentDeclaredAt;
    }

    public Integer getSlaTargetMinutes() {
        return slaTargetMinutes;
    }

    public LocalDateTime getSlaDueAt() {
        return slaDueAt;
    }

    public SlaStatus getSlaStatus() {
        return slaStatus;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setStatus(CaseStatus status) {
        this.status = status;
    }

    public void setSeverity(CaseSeverity severity) {
        this.severity = severity;
    }

    public void setAssignmentGroup(Team assignmentGroup) {
        this.assignmentGroup = assignmentGroup;
    }

    public void setAssignee(User assignee) {
        this.assignee = assignee;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) {
        this.acknowledgedAt = acknowledgedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }

    public void setSlaPausedAt(LocalDateTime slaPausedAt) {
        this.slaPausedAt = slaPausedAt;
    }

    public void setTotalPausedMinutes(Long totalPausedMinutes) {
        this.totalPausedMinutes = totalPausedMinutes;
    }

    public void setSlaPauseReason(String slaPauseReason) {
        this.slaPauseReason = slaPauseReason;
    }

    public void setMajorIncident(Boolean majorIncident) {
        this.majorIncident = majorIncident;
    }

    public void setMajorIncidentDeclaredAt(LocalDateTime majorIncidentDeclaredAt) {
        this.majorIncidentDeclaredAt = majorIncidentDeclaredAt;
    }

    public void setSlaTargetMinutes(Integer slaTargetMinutes) {
        this.slaTargetMinutes = slaTargetMinutes;
    }

    public void setSlaDueAt(LocalDateTime slaDueAt) {
        this.slaDueAt = slaDueAt;
    }

    public void setSlaStatus(SlaStatus slaStatus) {
        this.slaStatus = slaStatus;
    }
}
