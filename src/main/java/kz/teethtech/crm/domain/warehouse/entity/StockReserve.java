package kz.teethtech.crm.domain.warehouse.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "t_stock_reserves")
@Getter
@Setter
public class StockReserve extends BaseEntity {

    @NotNull
    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @NotNull
    @Column(name = "order_task_id", nullable = false)
    private UUID orderTaskId;

    @NotNull
    @Column(name = "nomenclature_id", nullable = false)
    private UUID nomenclatureId;

    @NotNull
    @Column(name = "reserved_quantity", nullable = false, precision = 12, scale = 4)
    private BigDecimal reservedQuantity;

    @Column(name = "standard_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal standardQuantity = BigDecimal.ZERO;

    @Column(name = "waste_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal wasteQuantity = BigDecimal.ZERO;
}
