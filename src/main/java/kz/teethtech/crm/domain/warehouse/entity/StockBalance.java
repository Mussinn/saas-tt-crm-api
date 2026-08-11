package kz.teethtech.crm.domain.warehouse.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

/**
 * Текущий остаток. Отдельно от Nomenclature намеренно: это горячая таблица,
 * на каждую строку которой может идти PESSIMISTIC_WRITE лок. Если бы остаток
 * жил в Nomenclature, конкурентное списание блокировало бы чтение справочника
 * (название, ед. изм.) теми частями системы, которым лок не нужен.
 */
@Entity
@Table(name = "t_stock_balance",
        uniqueConstraints = @UniqueConstraint(columnNames = "nomenclature_id"))
@Getter @Setter
public class StockBalance extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nomenclature_id", nullable = false)
    private Nomenclature nomenclature;

    @Column(name = "quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal quantity = BigDecimal.ZERO;

    @Version
    @Column(name = "version")
    private Long version;
}