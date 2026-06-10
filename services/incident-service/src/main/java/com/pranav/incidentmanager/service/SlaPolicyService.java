package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.SlaPolicyRequestDTO;
import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.SlaPolicy;
import com.pranav.incidentmanager.exception.ResourceNotFoundException;
import com.pranav.incidentmanager.repository.SlaPolicyRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SlaPolicyService {

    private final SlaPolicyRepository slaPolicyRepository;
    private final SlaPolicySyncService slaPolicySyncService;

    public SlaPolicyService(SlaPolicyRepository slaPolicyRepository,
                            SlaPolicySyncService slaPolicySyncService) {
        this.slaPolicyRepository = slaPolicyRepository;
        this.slaPolicySyncService = slaPolicySyncService;
    }

    @PostConstruct
    public void seedDefaults() {
        ensureDefault(CaseSeverity.CRITICAL, 15, 60, 75, "S1 enterprise default");
        ensureDefault(CaseSeverity.HIGH, 30, 240, 75, "S2 enterprise default");
        ensureDefault(CaseSeverity.MEDIUM, 120, 1440, 75, "S3 enterprise default");
        ensureDefault(CaseSeverity.LOW, 480, 7200, 75, "S4 enterprise default");
    }

    public List<SlaPolicy> getAll() {
        return slaPolicyRepository.findAll();
    }

    public SlaPolicy getBySeverity(CaseSeverity severity) {
        return slaPolicyRepository.findBySeverityAndActiveTrue(severity)
                .orElseThrow(() -> new ResourceNotFoundException("Active SLA policy not found for severity " + severity));
    }

    public SlaPolicy createOrUpdate(SlaPolicyRequestDTO dto) {
        CaseSeverity severity = CaseSeverity.valueOf(dto.getSeverity());
        SlaPolicy policy = slaPolicyRepository.findBySeverity(severity)
                .orElseGet(SlaPolicy::new);

        policy.setSeverity(severity);
        policy.setTargetMinutes(dto.getTargetMinutes());
        policy.setAcknowledgementTargetMinutes(resolveAcknowledgementTargetMinutes(dto, severity));
        policy.setWarningThresholdPercent(dto.getWarningThresholdPercent());
        policy.setActive(dto.isActive());
        policy.setDescription(dto.getDescription());

        SlaPolicy savedPolicy = slaPolicyRepository.save(policy);
        slaPolicySyncService.syncPolicy(dto);
        return savedPolicy;
    }

    private void ensureDefault(CaseSeverity severity,
                               int acknowledgementTargetMinutes,
                               int targetMinutes,
                               int thresholdPercent,
                               String description) {
        if (slaPolicyRepository.findBySeverityAndActiveTrue(severity).isPresent()) {
            return;
        }

        SlaPolicy policy = new SlaPolicy();
        policy.setSeverity(severity);
        policy.setTargetMinutes(targetMinutes);
        policy.setAcknowledgementTargetMinutes(acknowledgementTargetMinutes);
        policy.setWarningThresholdPercent(thresholdPercent);
        policy.setActive(true);
        policy.setDescription(description);
        slaPolicyRepository.save(policy);
    }

    private Integer resolveAcknowledgementTargetMinutes(SlaPolicyRequestDTO dto, CaseSeverity severity) {
        if (dto.getAcknowledgementTargetMinutes() != null) {
            return dto.getAcknowledgementTargetMinutes();
        }
        return defaultAcknowledgementTargetMinutes(severity);
    }

    private int defaultAcknowledgementTargetMinutes(CaseSeverity severity) {
        return switch (severity) {
            case CRITICAL -> 15;
            case HIGH -> 30;
            case MEDIUM -> 120;
            case LOW -> 480;
        };
    }
}
