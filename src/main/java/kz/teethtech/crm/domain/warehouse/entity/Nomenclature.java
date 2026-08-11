package kz.teethtech.crm.domain.warehouse.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Entity
@Table(name = "t_nomenclature")
@Getter @Setter
public class Nomenclature extends SoftDeleteBaseEntity {

    @Column(name = "code", nullable = false, unique = true)
    private String code;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "unit", nullable = false)
    private String unit;

    @Column(name = "min_stock_level", precision = 19, scale = 4)
    private BigDecimal minStockLevel;

    @Column(name = "active", nullable = false)
    private boolean active = true;
}