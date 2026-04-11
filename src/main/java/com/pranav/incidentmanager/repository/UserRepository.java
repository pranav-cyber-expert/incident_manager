package com.pranav.incidentmanager.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.pranav.incidentmanager.entity.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}
