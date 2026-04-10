package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.gateway.entity.security.RoleEntity;
import com.jilet.brickz.gateway.enumeration.security.BrickzStandardRole;
import com.jilet.brickz.gateway.repository.security.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleRegistryTest {

    @Mock
    private RoleRepository roleRepository;

    private RoleRegistry roleRegistry;

    @BeforeEach
    void setUp() {
        roleRegistry = new RoleRegistry(roleRepository);
    }

    @Test
    void load_populatesRoleCacheForAllStandardRoles() {
        RoleEntity standardUser = new RoleEntity();
        standardUser.setName("STANDARD_USER");
        RoleEntity admin = new RoleEntity();
        admin.setName("ADMIN");
        when(roleRepository.findAll()).thenReturn(List.of(admin, standardUser));

        roleRegistry.load();

        assertEquals("STANDARD_USER", roleRegistry.get(BrickzStandardRole.STANDARD_USER).getName());
        assertEquals("ADMIN", roleRegistry.get(BrickzStandardRole.ADMIN).getName());
    }

    @Test
    void load_throwsWhenAnyStandardRoleIsMissing() {
        RoleEntity standardUser = new RoleEntity();
        standardUser.setName("STANDARD_USER");
        when(roleRepository.findAll()).thenReturn(List.of(standardUser));

        assertThrows(IllegalStateException.class, () -> roleRegistry.load());
    }
}

