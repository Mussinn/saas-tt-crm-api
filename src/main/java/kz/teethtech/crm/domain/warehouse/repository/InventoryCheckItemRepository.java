package kz.teethtech.crm.domain.warehouse.repository;

import kz.teethtech.crm.domain.warehouse.entity.InventoryCheckItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.UUID;

@Repository
public interface InventoryCheckItemRepository extends JpaRepository<InventoryCheckItem, UUID> {
    @Modifying
    @Query(value = """
        INSERT INTO t_inventory_check_item (id, inventory_check_id, nomenclature_id, expected_quantity, created_at, updated_at)
        SELECT 
            gen_random_uuid(), 
            :checkId, 
            n.id, 
            COALESCE(sb.quantity, 0), 
            NOW(), 
            NOW()
        FROM t_nomenclature n
        LEFT JOIN t_stock_balance sb ON sb.nomenclature_id = n.id
        WHERE n.active = true AND n.deleted_at IS NULL
        """, nativeQuery = true)
    void bulkInsertItemsForCheck(@Param("checkId") UUID checkId);

    @Modifying
    @Query("DELETE FROM InventoryCheckItem i WHERE i.inventoryCheck.id = :checkId")
    void deleteAllByCheckId(@Param("checkId") UUID checkId);

    @Modifying
    @Query("UPDATE InventoryCheckItem i SET i.actualQuantity = :qty, i.updatedAt = CURRENT_TIMESTAMP " +
            "WHERE i.id = :id AND i.inventoryCheck.id = :checkId")
    int updateActualQuantity(@Param("checkId") UUID checkId, @Param("id") UUID id, @Param("qty") BigDecimal qty);

    @Query("SELECT COUNT(i) > 0 FROM InventoryCheckItem i WHERE i.inventoryCheck.id = :checkId AND i.actualQuantity IS NULL")
    boolean existsUncountedItems(@Param("checkId") UUID checkId);
}
