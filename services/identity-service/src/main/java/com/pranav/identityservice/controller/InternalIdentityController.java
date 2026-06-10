package com.pranav.identityservice.controller;

import com.pranav.identityservice.dto.IdentityTeamReferenceDTO;
import com.pranav.identityservice.dto.IdentityUserReferenceDTO;
import com.pranav.identityservice.entity.Team;
import com.pranav.identityservice.entity.User;
import com.pranav.identityservice.service.TeamService;
import com.pranav.identityservice.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/identity")
public class InternalIdentityController {

    private final TeamService teamService;
    private final UserService userService;

    public InternalIdentityController(TeamService teamService, UserService userService) {
        this.teamService = teamService;
        this.userService = userService;
    }

    @GetMapping("/teams/{id}")
    public IdentityTeamReferenceDTO getTeam(@PathVariable Long id) {
        Team team = teamService.getTeamById(id);
        return new IdentityTeamReferenceDTO(team.getId(), team.getName());
    }

    @GetMapping("/users/{id}")
    public IdentityUserReferenceDTO getUser(@PathVariable Long id) {
        User user = userService.getUserById(id);
        return new IdentityUserReferenceDTO(user.getId(), user.getUsername(), user.getEmail(), user.getRole().getName());
    }
}
