package com.jilet.brickz.gateway.entity.security;

import com.jilet.brickz.gateway.util.hibernate.UlidGenerated;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.util.Set;

@Table(name = "T_ROLE")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RoleEntity {

    @Id
    @UlidGenerated
    @Column(name = "DB_ID", nullable = false, updatable = false, unique = true)
    private String dbId;

    @UuidGenerator
    @Column(name = "ID", nullable = false, updatable = false, unique = true)
    private String id;

    @Column(name = "NAME", nullable = false, unique = true)
    private String name;

    @JoinTable(name = "JT_ROLE_AUTHORITY",
            joinColumns = @JoinColumn(name = "ROLE_DB_ID", referencedColumnName = "DB_ID"),
            inverseJoinColumns = @JoinColumn(name = "AUTHORITY_DB_ID", referencedColumnName = "DB_ID"),
            uniqueConstraints = @UniqueConstraint(
                    name = "UK_JT_ROLE_AUTHORITY_ROLE_AUTH",
                    columnNames = {"ROLE_DB_ID", "AUTHORITY_DB_ID"}
            ))
    @ManyToMany(fetch = FetchType.LAZY)
    private Set<AuthorityEntity> authorities;
}
