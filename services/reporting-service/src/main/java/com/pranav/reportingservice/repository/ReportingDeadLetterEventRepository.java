package com.pranav.reportingservice.repository;

import com.pranav.reportingservice.entity.ReportingDeadLetterEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportingDeadLetterEventRepository extends JpaRepository<ReportingDeadLetterEvent, Long> {

    List<ReportingDeadLetterEvent> findAllByOrderByFailedAtDesc();
}
