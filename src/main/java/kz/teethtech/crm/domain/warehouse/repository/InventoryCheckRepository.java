package kz.teethtech.crm.domain.warehouse.repository;

import kz.teethtech.crm.domain.warehouse.dto.InventoryCheckItemDto;
import kz.teethtech.crm.domain.warehouse.entity.InventoryCheck;
import kz.teethtech.crm.domain.warehouse.entity.InventoryStatusRule;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface InventoryCheckRepository extends JpaRepository<InventoryCheck, UUID> {
    boolean existsByStatusLocksWarehouseTrue();
    List<InventoryCheck> findAllByStatusCodeOrderByCreatedAtDesc(String statusCode);
    List<InventoryCheck> findAllByOrderByCreatedAtDesc();

    @Query("""
        SELECT new kz.teethtech.crm.domain.warehouse.dto.InventoryCheckItemDto(
            i.id, n.id, n.name, n.unit, i.expectedQuantity, i.actualQuantity,
            (COALESCE(i.actualQuantity, 0) - i.expectedQuantity)
        )
        FROM InventoryCheckItem i
        JOIN i.nomenclature n
        WHERE i.inventoryCheck.id = :checkId
    """)
    Slice<InventoryCheckItemDto> findItemsByCheckId(@Param("checkId") UUID checkId, Pageable pageable);
}
