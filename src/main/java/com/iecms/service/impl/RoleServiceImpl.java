package com.iecms.service.impl;

import com.iecms.entity.Role;
import com.iecms.repository.RoleRepository;
import com.iecms.service.RoleService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service // ANNOTATION QUAN TRỌNG NHẤT ĐỂ SPRING NHẬN DIỆN
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;

    // Dependency Injection
    public RoleServiceImpl(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    public List<Role> getAllActiveRoles() {
        return roleRepository.findAll();
    }
}
