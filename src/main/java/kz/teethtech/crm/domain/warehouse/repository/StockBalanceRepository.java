package kz.teethtech.crm.domain.warehouse.repository;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import kz.teethtech.crm.domain.warehouse.dto.StockItemDto;
import kz.teethtech.crm.domain.warehouse.entity.StockBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StockBalanceRepository extends JpaRepository<StockBalance, UUID> {

    Optional<StockBalance> findByNomenclatureId(UUID nomenclatureId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "0")})
    @Query("SELECT s FROM StockBalance s WHERE s.nomenclature.id = :nomenclatureId")
    Optional<StockBalance> findByNomenclatureIdForUpdate(@Param("nomenclatureId") UUID nomenclatureId);

    @Query("""
        SELECT new kz.teethtech.crm.domain.warehouse.dto.StockItemDto(
            n.id, 
            n.name, 
            n.unit, 
            COALESCE(sb.quantity, 0), 
            n.minStockLevel
        )
        FROM Nomenclature n
        LEFT JOIN StockBalance sb ON sb.nomenclature.id = n.id
        WHERE n.active = true AND n.deletedAt IS NULL
    """)
    List<StockItemDto> findAllStockItemsSummary();

    @Modifying
    @Query(value = """
        UPDATE t_stock_balance sb
        SET quantity = item.actual_quantity,
            updated_at = :now,
            version = COALESCE(sb.version, 0) + 1
        FROM t_inventory_check_item item
        WHERE sb.nomenclature_id = item.nomenclature_id
          AND item.inventory_check_id = :checkId
        """, nativeQuery = true)
    void bulkUpdateBalancesFromInventory(@Param("checkId") UUID checkId, @Param("now") ZonedDateTime now);

    @Modifying
    @Query(value = """
        INSERT INTO t_stock_balance (id, nomenclature_id, quantity, version, created_at, updated_at)
        SELECT gen_random_uuid(), item.nomenclature_id, 0, 0, :now, :now
        FROM t_inventory_check_item item
        WHERE item.inventory_check_id = :checkId
          AND NOT EXISTS (
              SELECT 1 FROM t_stock_balance sb WHERE sb.nomenclature_id = item.nomenclature_id
          )
        ON CONFLICT (nomenclature_id) DO NOTHING
        """, nativeQuery = true)
    void bulkInsertMissingBalancesForInventory(@Param("checkId") UUID checkId, @Param("now") ZonedDateTime now);
}
