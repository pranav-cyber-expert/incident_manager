package com.pranav.identityservice.service;

import com.pranav.identityservice.entity.Team;
import com.pranav.identityservice.exception.ResourceNotFoundException;
import com.pranav.identityservice.repository.TeamRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeamService {

    private final TeamRepository teamRepository;

    public TeamService(TeamRepository teamRepository) {
        this.teamRepository = teamRepository;
    }

    @CacheEvict(value = {"identityTeams", "identityTeamById"}, allEntries = true)
    public Team saveTeam(Team team) {
        return teamRepository.save(team);
    }

    @Cacheable("identityTeams")
    public List<Team> getAllTeams() {
        return teamRepository.findAll();
    }

    @Cacheable(value = "identityTeamById", key = "#id")
    public Team getTeamById(Long id) {
        return teamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found"));
    }
}
