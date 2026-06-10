package com.pranav.incidentmanager.controller;

import com.pranav.incidentmanager.dto.SlaPolicyRequestDTO;
import com.pranav.incidentmanager.entity.SlaPolicy;
import com.pranav.incidentmanager.service.SlaPolicyService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/sla-policies")
@PreAuthorize("hasAuthority('ADMIN')")
public class SlaPolicyController {

    private final SlaPolicyService slaPolicyService;

    public SlaPolicyController(SlaPolicyService slaPolicyService) {
        this.slaPolicyService = slaPolicyService;
    }

    @GetMapping
    public List<SlaPolicy> getAll() {
        return slaPolicyService.getAll();
    }

    @PostMapping
    public SlaPolicy createOrUpdate(@RequestBody SlaPolicyRequestDTO dto) {
        return slaPolicyService.createOrUpdate(dto);
    }
}
