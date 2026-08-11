package kz.teethtech.crm.domain.warehouse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "t_inventory_status_rules") @Getter @Setter
public class InventoryStatusRule {
    @Id private String code;
    private String name;
    @Column(name="is_initial") private boolean initial;
    @Column(name="locks_warehouse") private boolean locksWarehouse;
    @Column(name="allows_counting") private boolean allowsCounting;
    @Column(name="marks_completed") private boolean marksCompleted;
    @Column(name="marks_cancelled") private boolean marksCancelled;
    @Column(name="is_terminal") private boolean terminal;
    @Column(name="is_active") private boolean active = true;
}
