package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.SlaPolicyRequestDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SlaPolicySyncService {

    private static final Logger log = LoggerFactory.getLogger(SlaPolicySyncService.class);

    private final PlatformGatewayService platformGatewayService;

    public SlaPolicySyncService(PlatformGatewayService platformGatewayService) {
        this.platformGatewayService = platformGatewayService;
    }

    public void syncPolicy(SlaPolicyRequestDTO dto) {
        try {
            platformGatewayService.upsertSlaPolicy(dto);
        } catch (Exception ex) {
            log.warn("Failed to sync SLA policy for severity {} to extracted SLA service: {}", dto.getSeverity(), ex.getMessage());
        }
    }
}
