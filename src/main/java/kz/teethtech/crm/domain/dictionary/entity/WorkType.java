package kz.teethtech.crm.domain.dictionary.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.Getter;
import lombok.Setter;

// WorkType.java
@Entity
@Table(name = "t_work_types")
@Getter
@Setter
public class WorkType extends SoftDeleteBaseEntity {

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false, unique = true)
    private String code;

    private String description;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;
}
