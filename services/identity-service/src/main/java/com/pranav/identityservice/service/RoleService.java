package com.pranav.identityservice.service;

import com.pranav.identityservice.entity.Role;
import com.pranav.identityservice.repository.RoleRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RoleService {

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @CacheEvict(value = "identityRoles", allEntries = true)
    public Role create(Role role) {
        return roleRepository.save(role);
    }

    @Cacheable("identityRoles")
    public List<Role> getAll() {
        return roleRepository.findAll();
    }
}
