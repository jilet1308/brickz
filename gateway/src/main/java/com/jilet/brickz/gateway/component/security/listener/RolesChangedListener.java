package com.jilet.brickz.gateway.component.security.listener;

import com.jilet.brickz.gateway.dto.ipc.RolesChangedEvent;
import com.jilet.brickz.gateway.service.security.RoleRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Log4j2
@Component
@RequiredArgsConstructor
public class RolesChangedListener {

    private final RoleRegistry roleRegistry;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRolesChanged(RolesChangedEvent event){
        roleRegistry.load();
        log.info("Role registry reloaded after roles table update: {}", event.reason());
    }

}
