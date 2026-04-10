package com.jilet.brickz.gateway.repository.security;

import com.jilet.brickz.gateway.entity.security.RoleEntity;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
@Lazy(false)
public interface RoleRepository extends JpaRepository<RoleEntity, String> {

}
