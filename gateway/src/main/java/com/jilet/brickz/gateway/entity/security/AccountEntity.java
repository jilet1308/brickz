package com.jilet.brickz.gateway.entity.security;

import com.jilet.brickz.gateway.util.hibernate.UlidGenerated;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Table(name = "T_ACCOUNT")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AccountEntity implements UserDetails {

    @Id
    @UlidGenerated
    @Column(name = "DB_ID", nullable = false, updatable = false, unique = true)
    private String dbId;

    @UlidGenerated
    @Column(name = "ID", nullable = false, updatable = false, unique = true)
    private String id;

    @Column(name = "USERNAME", nullable = false, unique = true)
    private String username;

    @Column(name = "PASSWORD", nullable = false)
    private String password;

    @Column(name = "NICKNAME", nullable = false)
    private String nickname;

    @Column(name = "MAIL_ADDRESS", nullable = false, unique = true)
    private String mailAddress;

    @Column(name = "PHONE_NUMBER", unique = true)
    private String phoneNumber;

    @Column(name = "EXPIRED", nullable = false)
    private Boolean expired = false;

    @Column(name = "LOCKED", nullable = false)
    private Boolean locked = false;

    @Column(name = "LOCKED_AT")
    private OffsetDateTime lockedAt;

    @Column(name = "ENABLED", nullable = false)
    private Boolean enabled = false;

    @Column(name = "DELETED", nullable = false)
    private Boolean deleted = false;

    @JoinTable(name = "JT_ACCOUNT_ROLE",
            joinColumns = @JoinColumn(name = "ACCOUNT_DB_ID", referencedColumnName = "DB_ID"),
            inverseJoinColumns = @JoinColumn(name = "ROLE_DB_ID", referencedColumnName = "DB_ID"),
            uniqueConstraints = @UniqueConstraint(
                    name = "UK_JT_ACCOUNT_ROLE_ACCOUNT_ROLE",
                    columnNames = {"ACCOUNT_DB_ID", "ROLE_DB_ID"}))
    @ManyToMany
    private Set<RoleEntity> roles;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (roles == null || roles.isEmpty()) {
            return Set.of();
        }

        return roles.stream()
                .filter(Objects::nonNull)
                .flatMap(role -> {
                    Set<AuthorityEntity> auths = role.getAuthorities();
                    return auths == null ? Stream.empty() : auths.stream();
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public @Nullable String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return !getExpired();
    }

    @Override
    public boolean isAccountNonLocked() {
        return !getLocked();
    }

    @Override
    public boolean isEnabled() {
        return getEnabled();
    }
}
