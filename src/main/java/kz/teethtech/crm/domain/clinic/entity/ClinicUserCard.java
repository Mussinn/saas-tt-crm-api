package kz.teethtech.crm.domain.clinic.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "t_clinic_user_cards",
        uniqueConstraints = @UniqueConstraint(columnNames = {"clinic_id", "full_name", "role"})
)
@Getter
@Setter
public class ClinicUserCard extends SoftDeleteBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "clinic_id", nullable = false)
    private Clinic clinic;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "role", nullable = false)
    private String role;
}