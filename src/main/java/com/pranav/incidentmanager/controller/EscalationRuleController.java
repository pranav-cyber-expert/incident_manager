package com.pranav.incidentmanager.controller;

import com.pranav.incidentmanager.dto.EscalationRuleRequestDTO;
import com.pranav.incidentmanager.entity.EscalationRule;
import com.pranav.incidentmanager.service.EscalationRuleService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/escalation-rules")
@PreAuthorize("hasAuthority('ADMIN')")
public class EscalationRuleController {

    private final EscalationRuleService escalationRuleService;

    public EscalationRuleController(EscalationRuleService escalationRuleService) {
        this.escalationRuleService = escalationRuleService;
    }

    @GetMapping
    public List<EscalationRule> getAll() {
        return escalationRuleService.getAll();
    }

    @PostMapping
    public EscalationRule createOrUpdate(@RequestBody EscalationRuleRequestDTO dto) {
        return escalationRuleService.createOrUpdate(dto);
    }
}
