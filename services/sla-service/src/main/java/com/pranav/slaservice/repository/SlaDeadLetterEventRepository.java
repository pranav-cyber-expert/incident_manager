package com.pranav.slaservice.repository;

import com.pranav.slaservice.entity.SlaDeadLetterEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SlaDeadLetterEventRepository extends JpaRepository<SlaDeadLetterEvent, Long> {

    List<SlaDeadLetterEvent> findAllByOrderByFailedAtDesc();
}
