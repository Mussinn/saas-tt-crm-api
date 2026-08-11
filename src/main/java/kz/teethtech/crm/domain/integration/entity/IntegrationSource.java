package kz.teethtech.crm.domain.integration.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "t_integration_sources") @Getter @Setter
public class IntegrationSource {
    @Id @Column(length = 32) private String code;
    @Column(nullable = false) private String name;
    @Column(name = "is_active", nullable = false) private boolean active;
}
