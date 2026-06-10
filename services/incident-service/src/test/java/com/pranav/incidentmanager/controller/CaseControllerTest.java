package com.pranav.incidentmanager.controller;

import com.pranav.incidentmanager.dto.ArchiveCaseRequestDTO;
import com.pranav.incidentmanager.dto.CaseCommentRequestDTO;
import com.pranav.incidentmanager.dto.CaseRcaRequestDTO;
import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.CaseStatus;
import com.pranav.incidentmanager.entity.Impact;
import com.pranav.incidentmanager.entity.Priority;
import com.pranav.incidentmanager.entity.SlaStatus;
import com.pranav.incidentmanager.entity.Urgency;
import com.pranav.incidentmanager.exception.BusinessRuleViolationException;
import com.pranav.incidentmanager.service.CaseAuditService;
import com.pranav.incidentmanager.service.CaseCommentService;
import com.pranav.incidentmanager.service.CaseRcaService;
import com.pranav.incidentmanager.service.CaseService;
import com.pranav.incidentmanager.service.CaseTimelineService;
import com.pranav.incidentmanager.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CaseControllerTest {

    @Mock
    private CaseService caseService;
    @Mock
    private CaseAuditService caseAuditService;
    @Mock
    private CaseCommentService caseCommentService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private CaseRcaService caseRcaService;
    @Mock
    private CaseTimelineService caseTimelineService;

    private CaseController controller;

    @BeforeEach
    void setUp() {
        controller = new CaseController(
                caseService,
                caseAuditService,
                caseCommentService,
                notificationService,
                caseRcaService,
                caseTimelineService
        );
    }

    @Test
    void deleteEndpointShouldCallSoftDeleteServicePath() {
        ArchiveCaseRequestDTO dto = new ArchiveCaseRequestDTO();
        dto.setReason("Retention archive");
        Authentication auth = auth("manager@ims.local", "MANAGER");

        controller.deleteCase(41L, dto, auth);

        verify(caseService).deleteCase(41L, "Retention archive", "MANAGER", "manager@ims.local");
    }

    @Test
    void archiveEndpointShouldReturnArchivedCaseMetadata() {
        ArchiveCaseRequestDTO dto = new ArchiveCaseRequestDTO();
        dto.setReason("Compliance archive");
        Case archived = incident(42L);
        archived.setDeletedAt(LocalDateTime.now());
        archived.setDeletedBy("admin@ims.local");
        archived.setDeletionReason("Compliance archive");
        when(caseService.archiveCase(42L, "Compliance archive", "ADMIN", "admin@ims.local"))
                .thenReturn(archived);

        var response = controller.archiveCase(42L, dto, auth("admin@ims.local", "ADMIN"));

        assertThat(response.getDeletedAt()).isNotNull();
        assertThat(response.getDeletedBy()).isEqualTo("admin@ims.local");
        assertThat(response.getDeletionReason()).isEqualTo("Compliance archive");
    }

    @Test
    void archivedCaseShouldNotReceiveCommentThroughControllerPath() {
        Case archived = archivedIncident(43L);
        CaseCommentRequestDTO dto = new CaseCommentRequestDTO();
        dto.setType("COMMENT");
        dto.setMessage("Should not be added");
        when(caseService.getCaseById(43L)).thenReturn(archived);
        BusinessRuleViolationException failure = new BusinessRuleViolationException("Archived case cannot be modified");
        org.mockito.Mockito.doThrow(failure)
                .when(caseService)
                .ensureCaseCanBeMutated(archived, "Terminal case comments cannot be changed");

        assertThatThrownBy(() -> controller.addCaseComment(43L, dto, auth("engineer@ims.local", "ENGINEER")))
                .isSameAs(failure);

        verify(caseCommentService, never()).addComment(org.mockito.Mockito.any(), org.mockito.Mockito.any(), org.mockito.Mockito.anyString());
    }

    @Test
    void archivedCaseShouldNotUpdateRcaThroughControllerPath() {
        Case archived = archivedIncident(44L);
        CaseRcaRequestDTO dto = new CaseRcaRequestDTO();
        dto.setOwner("problem-manager");
        when(caseService.getCaseById(44L)).thenReturn(archived);
        BusinessRuleViolationException failure = new BusinessRuleViolationException("Archived case cannot be modified");
        org.mockito.Mockito.doThrow(failure)
                .when(caseService)
                .ensureCaseCanBeMutated(archived, "Terminal case RCA cannot be changed");

        assertThatThrownBy(() -> controller.updateCaseRca(44L, dto, auth("engineer@ims.local", "ENGINEER")))
                .isSameAs(failure);

        verify(caseRcaService, never()).upsert(org.mockito.Mockito.any(), org.mockito.Mockito.any(), org.mockito.Mockito.anyString());
    }

    @Test
    void archivedCaseRcaReadShouldNotAutoCreateRca() {
        Case archived = archivedIncident(45L);
        when(caseService.getCaseById(45L)).thenReturn(archived);

        controller.getCaseRca(45L);

        verify(caseRcaService).getExisting(45L);
        verify(caseRcaService, never()).getOrCreate(org.mockito.Mockito.anyLong(), org.mockito.Mockito.any());
    }

    private Authentication auth(String name, String role) {
        return new TestingAuthenticationToken(name, "n/a", List.of(new SimpleGrantedAuthority(role)));
    }

    private Case archivedIncident(Long id) {
        Case incident = incident(id);
        incident.setDeletedAt(LocalDateTime.now());
        incident.setDeletedBy("manager@ims.local");
        incident.setDeletionReason("Archived");
        return incident;
    }

    private Case incident(Long id) {
        Case incident = new Case();
        incident.setId(id);
        incident.setTitle("Archive gate");
        incident.setDescription("Release gate fixture");
        incident.setSeverity(CaseSeverity.HIGH);
        incident.setImpact(Impact.HIGH);
        incident.setUrgency(Urgency.MEDIUM);
        incident.setPriority(Priority.P2);
        incident.setStatus(CaseStatus.RESOLVED);
        incident.setAssignmentGroupName("Service Desk");
        incident.setSlaTargetMinutes(240);
        incident.setSlaStatus(SlaStatus.ON_TRACK);
        incident.setAckSlaDueAt(LocalDateTime.now().plusMinutes(30));
        incident.setAckSlaStatus(SlaStatus.MET);
        incident.setCreatedAt(LocalDateTime.now().minusHours(1));
        incident.setResolvedAt(LocalDateTime.now());
        incident.setSlaDueAt(LocalDateTime.now().plusHours(3));
        incident.setTotalPausedMinutes(0L);
        incident.setMajorIncident(false);
        return incident;
    }
}
