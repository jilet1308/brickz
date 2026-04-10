package com.jilet.brickz.gateway.repository.security;

import com.jilet.brickz.gateway.entity.security.AccountEntity;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
@Lazy(false)
public interface AccountRepository extends JpaRepository<AccountEntity, String> {

    @Query("""
    SELECT DISTINCT a FROM AccountEntity a
    LEFT JOIN FETCH a.roles r
    LEFT JOIN FETCH r.authorities
    WHERE a.username = :username
    AND a.deleted = false
    """)
    Optional<AccountEntity> findNonDeletedByUsernameWithRolesAndAuthorities(String username);

    Optional<AccountEntity> findByUsernameAndDeletedFalse(String username);

    Optional<AccountEntity> findByMailAddressAndDeletedFalse(String mailAddress);

    Optional<AccountEntity> findByPhoneNumberAndDeletedFalse(String phoneNumber);

    @Modifying
    @Query("UPDATE AccountEntity a SET a.locked = true, a.lockedAt = :lockedAt WHERE a.username = :username AND a.deleted = false")
    int lockByUsername(String username, OffsetDateTime lockedAt);

}
