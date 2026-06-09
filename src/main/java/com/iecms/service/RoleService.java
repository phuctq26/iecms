package com.iecms.service;

import com.iecms.entity.Role;
import com.iecms.repository.RoleRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RoleService  {

    private final RoleRepository roleRepository;

    // Dependency Injection
    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public List<Role> getAllActiveRoles() {
        return roleRepository.findAll();
    }
}
