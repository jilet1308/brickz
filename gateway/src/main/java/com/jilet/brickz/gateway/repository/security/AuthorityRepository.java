package com.jilet.brickz.gateway.repository.security;

import com.jilet.brickz.gateway.entity.security.AuthorityEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuthorityRepository extends JpaRepository<AuthorityEntity, String> {
}
