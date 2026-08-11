package kz.teethtech.crm.domain.warehouse.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Entity
@Table(name = "t_inventory_check_item")
@Getter @Setter
public class InventoryCheckItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_check_id", nullable = false)
    private InventoryCheck inventoryCheck;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nomenclature_id", nullable = false)
    private Nomenclature nomenclature;

    @Column(name = "expected_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal expectedQuantity;

    @Column(name = "actual_quantity", precision = 19, scale = 4)
    private BigDecimal actualQuantity;

    @Transient
    public BigDecimal getDiscrepancy() {
        if (actualQuantity == null) return null;
        return actualQuantity.subtract(expectedQuantity);
    }
}