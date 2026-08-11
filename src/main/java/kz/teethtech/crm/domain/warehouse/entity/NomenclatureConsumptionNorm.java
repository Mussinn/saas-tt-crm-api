package kz.teethtech.crm.domain.warehouse.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "t_nomenclature_consumption_norms", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"work_type_id", "material_id", "nomenclature_id"})
})
@Getter
@Setter
public class NomenclatureConsumptionNorm extends BaseEntity {

    @NotNull
    @Column(name = "work_type_id", nullable = false)
    private UUID workTypeId;

    @NotNull
    @Column(name = "material_id", nullable = false)
    private UUID materialId;

    @NotNull
    @Column(name = "nomenclature_id", nullable = false)
    private UUID nomenclatureId;

    @NotNull
    @Column(name = "norm_quantity", nullable = false, precision = 12, scale = 4)
    private BigDecimal normQuantity; // Расход на 1 единицу (например, 1.5000 грамма)

    @Column(name = "waste_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal wastePercent = BigDecimal.ZERO;
}
