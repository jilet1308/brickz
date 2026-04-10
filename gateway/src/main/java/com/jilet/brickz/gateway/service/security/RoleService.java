package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.gateway.dto.ipc.RolesChangedEvent;
import com.jilet.brickz.gateway.repository.security.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Lazy(false)
public class RoleService {

    //TODO: change method handles to use dtos
    private final RoleRepository roleRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void createRole(String roleName){
        //TODO: persist role
        eventPublisher.publishEvent(new RolesChangedEvent("created: " + roleName));
    }

    @Transactional
    public void deleteRole(String roleName){
        //TODO: delete role
        eventPublisher.publishEvent(new RolesChangedEvent("deleted: " + roleName));
    }

}
