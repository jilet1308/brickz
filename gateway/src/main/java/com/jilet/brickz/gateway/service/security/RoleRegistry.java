package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.gateway.entity.security.RoleEntity;
import com.jilet.brickz.gateway.enumeration.security.BrickzStandardRole;
import com.jilet.brickz.gateway.repository.security.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RoleRegistry {

    private final RoleRepository roleRepository;
    private volatile Map<BrickzStandardRole, RoleEntity> roleCache;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional(readOnly = true)
    public void load(){
        List<RoleEntity> roles = roleRepository.findAll();
        Map<BrickzStandardRole, RoleEntity> resolved = new EnumMap<>(BrickzStandardRole.class);

        for (BrickzStandardRole standardRole : BrickzStandardRole.values()) {
            RoleEntity matchingRole = roles.stream()
                    .filter(role -> standardRole.getName().equals(role.getName()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Failed to fetch the matching standard role from the DB. Does roleName: " + standardRole.getName() + " exist in the DB?"));
            resolved.put(standardRole, matchingRole);
        }
        roleCache = Map.copyOf(resolved);
    }


    public RoleEntity get(BrickzStandardRole role){
        return roleCache.get(role);
    }


}
