package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamRepository extends JpaRepository<Team, Long> {
}
