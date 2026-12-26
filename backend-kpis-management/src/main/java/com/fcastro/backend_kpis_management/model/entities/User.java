package com.fcastro.backend_kpis_management.model.entities;

import java.util.HashSet;
import java.util.Set;

import com.fcastro.backend_kpis_management.model.enums.Role;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Data
@Entity
@Table(name = "users")
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private Boolean active = true;

    /** true tras un alta o reset con contraseña temporal; se apaga al cambiarla en Mi perfil. */
    @Column(name = "must_change_password", nullable = false)
    private Boolean mustChangePassword = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role;

    /** Solo para STORE_ADMIN (y ADVISER a futuro). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Store store;

    /** Previsto para gamificación; sin uso por ahora. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "adviser_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Adviser adviser;

    /** Zonas del ZONE_COORDINATOR. */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_zone",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "zone_id")
    )
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Set<Zone> zones = new HashSet<>();
}
