package kz.teethtech.crm.domain.dictionary.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.Getter;
import lombok.Setter;

// Color.java
@Entity
@Table(name = "t_colors")
@Getter
@Setter
public class Color extends SoftDeleteBaseEntity {

    @Column(nullable = false, unique = true)
    private String code;

    private String name;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;
}