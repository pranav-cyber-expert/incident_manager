package com.pranav.apigateway.controller;

import com.pranav.apigateway.service.GatewayProxyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/gateway")
public class GatewayIdentityController {

    private final GatewayProxyService gatewayProxyService;

    public GatewayIdentityController(GatewayProxyService gatewayProxyService) {
        this.gatewayProxyService = gatewayProxyService;
    }

    @PostMapping("/auth/login")
    public ResponseEntity<String> login(@RequestBody Object request) {
        return gatewayProxyService.login(request);
    }

    @PostMapping("/users/{roleName}")
    public ResponseEntity<String> createUser(@PathVariable String roleName,
                                             @RequestBody Object request) {
        return gatewayProxyService.createUser(roleName, request);
    }

    @GetMapping("/roles")
    public ResponseEntity<String> getRoles() {
        return gatewayProxyService.getRoles();
    }

    @PostMapping("/roles")
    public ResponseEntity<String> createRole(@RequestBody Object request) {
        return gatewayProxyService.createRole(request);
    }

    @GetMapping("/teams")
    public ResponseEntity<String> getTeams() {
        return gatewayProxyService.getTeams();
    }

    @GetMapping("/teams/{id}")
    public ResponseEntity<String> getTeam(@PathVariable Long id) {
        return gatewayProxyService.getTeam(id);
    }

    @PostMapping("/teams")
    public ResponseEntity<String> createTeam(@RequestBody Object request) {
        return gatewayProxyService.createTeam(request);
    }
}
