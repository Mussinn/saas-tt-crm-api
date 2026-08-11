package kz.teethtech.crm.domain.clinic.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.Getter;
import lombok.Setter;

// Clinic.java
@Entity
@Table(name = "t_clinics")
@Getter @Setter
public class Clinic extends SoftDeleteBaseEntity {

    @Column(nullable = false)
    private String name;

    private String address;

    private String phone;

    private String email;

    @Column(name = "contact_person")
    private String contactPerson;

    private String bin;

    private Integer discountPercent;
}