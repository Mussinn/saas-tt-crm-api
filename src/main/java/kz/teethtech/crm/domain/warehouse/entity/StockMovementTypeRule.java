package kz.teethtech.crm.domain.warehouse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "t_stock_movement_types") @Getter @Setter
public class StockMovementTypeRule {
    @Id private String code;
    private String name;
    @Column(name="increases_stock") private boolean increasesStock;
    @Column(name="decreases_stock") private boolean decreasesStock;
    @Column(name="is_inventory_adjustment") private boolean inventoryAdjustment;
    @Column(name="is_active") private boolean active = true;
}
