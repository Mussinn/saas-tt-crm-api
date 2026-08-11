package kz.teethtech.crm.domain.warehouse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Entity @Table(name = "t_stock_level_rules") @Getter @Setter
public class StockLevelRule {
    @Id private String code;
    private String name;
    @Column(name="min_ratio") private BigDecimal minRatio;
    @Column(name="max_ratio") private BigDecimal maxRatio;
    @Column(name="counts_as_low") private boolean countsAsLow;
    @Column(name="color_hex") private String colorHex;
    @Column(name="sort_order") private Integer sortOrder;
    @Column(name="is_active") private boolean active = true;
}
