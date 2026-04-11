package com.pranav.slaservice.repository;

import com.pranav.slaservice.entity.SlaPolicyProjection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SlaPolicyProjectionRepository extends JpaRepository<SlaPolicyProjection, Long> {
    Optional<SlaPolicyProjection> findBySeverity(String severity);
    Optional<SlaPolicyProjection> findBySeverityAndActiveTrue(String severity);
}
