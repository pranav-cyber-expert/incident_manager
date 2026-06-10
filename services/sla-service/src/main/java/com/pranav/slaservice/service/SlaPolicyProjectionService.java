package com.pranav.slaservice.service;

import com.pranav.slaservice.dto.SlaPolicyRequestDTO;
import com.pranav.slaservice.entity.SlaPolicyProjection;
import com.pranav.slaservice.repository.SlaPolicyProjectionRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SlaPolicyProjectionService {

    private final SlaPolicyProjectionRepository repository;

    public SlaPolicyProjectionService(SlaPolicyProjectionRepository repository) {
        this.repository = repository;
    }

    @PostConstruct
    public void seedDefaults() {
        ensureDefault("CRITICAL", 60, 75, "S1 enterprise default");
        ensureDefault("HIGH", 240, 75, "S2 enterprise default");
        ensureDefault("MEDIUM", 1440, 75, "S3 enterprise default");
        ensureDefault("LOW", 7200, 75, "S4 enterprise default");
    }

    public List<SlaPolicyProjection> getAll() {
        return repository.findAll();
    }

    @Cacheable(value = "slaPolicies", key = "#severity")
    public SlaPolicyProjection getActiveBySeverity(String severity) {
        return repository.findBySeverityAndActiveTrue(severity)
                .orElseThrow(() -> new IllegalArgumentException("Active SLA policy not found for severity " + severity));
    }

    @CacheEvict(value = "slaPolicies", allEntries = true)
    public SlaPolicyProjection createOrUpdate(SlaPolicyRequestDTO dto) {
        SlaPolicyProjection projection = repository.findBySeverity(dto.getSeverity())
                .orElseGet(SlaPolicyProjection::new);
        projection.setSeverity(dto.getSeverity());
        projection.setTargetMinutes(dto.getTargetMinutes());
        projection.setWarningThresholdPercent(dto.getWarningThresholdPercent());
        projection.setActive(dto.isActive());
        projection.setDescription(dto.getDescription());
        return repository.save(projection);
    }

    private void ensureDefault(String severity, int targetMinutes, int thresholdPercent, String description) {
        if (repository.findBySeverityAndActiveTrue(severity).isPresent()) {
            return;
        }

        SlaPolicyProjection projection = new SlaPolicyProjection();
        projection.setSeverity(severity);
        projection.setTargetMinutes(targetMinutes);
        projection.setWarningThresholdPercent(thresholdPercent);
        projection.setActive(true);
        projection.setDescription(description);
        repository.save(projection);
    }
}
