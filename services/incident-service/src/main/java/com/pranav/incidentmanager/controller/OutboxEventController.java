package com.pranav.incidentmanager.controller;

import com.pranav.incidentmanager.dto.OutboxEventResponseDTO;
import com.pranav.incidentmanager.service.OutboxEventService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/outbox-events")
@PreAuthorize("hasAuthority('ADMIN')")
public class OutboxEventController {

    private final OutboxEventService outboxEventService;

    public OutboxEventController(OutboxEventService outboxEventService) {
        this.outboxEventService = outboxEventService;
    }

    @GetMapping
    public List<OutboxEventResponseDTO> getAll() {
        return outboxEventService.getAll();
    }
}
