package com.stockrecommendation.user.entity;

import com.stockrecommendation.common.entity.BaseEntity;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "user_roles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class UserRole extends BaseEntity {

    @EmbeddedId // To define a composite primary key by embedding a custom key class containing multiple fields into an entity
    private UserRoleId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("userId")   // To map the primary key of an entity to the primary key of its associated entity, allowing both entities to share the same primary key value.
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("roleId")   // To map the primary key of an entity to the primary key of its associated entity, allowing both entities to share the same primary key value.
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;
}
