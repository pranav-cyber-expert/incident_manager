package com.pranav.apigateway.controller;

import com.pranav.apigateway.service.GatewayProxyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/gateway/incidents")
public class GatewayIncidentController {

    private final GatewayProxyService gatewayProxyService;

    public GatewayIncidentController(GatewayProxyService gatewayProxyService) {
        this.gatewayProxyService = gatewayProxyService;
    }

    @GetMapping("/search")
    public ResponseEntity<String> searchIncidents(@RequestParam(required = false) String status,
                                                  @RequestParam(required = false) String severity,
                                                  @RequestParam(required = false) String slaStatus,
                                                  @RequestParam(required = false) Long teamId,
                                                  @RequestParam(required = false) Long assigneeId,
                                                  @RequestParam(required = false) Boolean majorIncident,
                                                  @RequestParam(required = false) String keyword) {
        return gatewayProxyService.searchIncidents(
                status,
                severity,
                slaStatus,
                teamId,
                assigneeId,
                majorIncident,
                keyword
        );
    }
}
