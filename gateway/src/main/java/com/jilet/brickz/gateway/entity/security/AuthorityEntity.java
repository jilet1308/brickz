package com.jilet.brickz.gateway.entity.security;

import com.jilet.brickz.gateway.util.hibernate.UlidGenerated;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;

@Table(name = "T_AUTHORITY")
@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class AuthorityEntity implements GrantedAuthority {

    @Id
    @UlidGenerated
    @Column(name = "DB_ID", nullable = false, updatable = false, unique = true)
    private String dbId;

    @Column(name = "AUTHORITY", nullable = false, updatable = false, unique = true)
    private String authority;

    @Override
    public @Nullable String getAuthority() {
        return authority;
    }
}

