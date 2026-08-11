package kz.teethtech.crm.domain.identity.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "t_roles")
@Getter
@Setter
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, nullable = false)
    private String code; // Например: "ROLE_GYPSUM"

    private String description;

    @Column(name = "system_managed", nullable = false)
    private boolean systemManaged;
}
