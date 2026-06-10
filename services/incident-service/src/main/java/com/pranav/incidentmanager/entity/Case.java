package com.pranav.incidentmanager.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Impact impact;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Urgency urgency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    private LocalDateTime createdAt;

    private LocalDateTime acknowledgedAt;

    @Column(nullable = false)
    private LocalDateTime ackSlaDueAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SlaStatus ackSlaStatus;

    private LocalDateTime resolvedAt;

    private LocalDateTime closedAt;

    private LocalDateTime deletedAt;

    private String deletedBy;

    @Column(length = 2000)
    private String deletionReason;

    private LocalDateTime slaPausedAt;

    private Long totalPausedMinutes;

    private String slaPauseReason;

    private Boolean majorIncident;

    private LocalDateTime majorIncidentDeclaredAt;

    private Integer slaTargetMinutes;

    private LocalDateTime slaDueAt;

    @Enumerated(EnumType.STRING)
    private SlaStatus slaStatus;

    private Long assignmentGroupId;

    private String assignmentGroupName;

    private Long assigneeId;

    private String assigneeEmail;

    public Case() {
    }

    public Case(Long id,
                String title,
                String description,
                CaseSeverity severity,
                CaseStatus status,
                Long assignmentGroupId,
                String assignmentGroupName) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.severity = severity;
        this.status = status;
        this.assignmentGroupId = assignmentGroupId;
        this.assignmentGroupName = assignmentGroupName;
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

    public Impact getImpact() {
        return impact;
    }

    public Urgency getUrgency() {
        return urgency;
    }

    public Priority getPriority() {
        return priority;
    }

    public Long getAssignmentGroupId() {
        return assignmentGroupId;
    }

    public String getAssignmentGroupName() {
        return assignmentGroupName;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public String getAssigneeEmail() {
        return assigneeEmail;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public LocalDateTime getAckSlaDueAt() {
        return ackSlaDueAt;
    }

    public SlaStatus getAckSlaStatus() {
        return ackSlaStatus;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public String getDeletedBy() {
        return deletedBy;
    }

    public String getDeletionReason() {
        return deletionReason;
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

    public void setImpact(Impact impact) {
        this.impact = impact;
    }

    public void setUrgency(Urgency urgency) {
        this.urgency = urgency;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public void setAssignmentGroupId(Long assignmentGroupId) {
        this.assignmentGroupId = assignmentGroupId;
    }

    public void setAssignmentGroupName(String assignmentGroupName) {
        this.assignmentGroupName = assignmentGroupName;
    }

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
    }

    public void setAssigneeEmail(String assigneeEmail) {
        this.assigneeEmail = assigneeEmail;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) {
        this.acknowledgedAt = acknowledgedAt;
    }

    public void setAckSlaDueAt(LocalDateTime ackSlaDueAt) {
        this.ackSlaDueAt = ackSlaDueAt;
    }

    public void setAckSlaStatus(SlaStatus ackSlaStatus) {
        this.ackSlaStatus = ackSlaStatus;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }

    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }

    public void setDeletedBy(String deletedBy) {
        this.deletedBy = deletedBy;
    }

    public void setDeletionReason(String deletionReason) {
        this.deletionReason = deletionReason;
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
