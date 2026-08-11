package kz.teethtech.crm.domain.warehouse.repository;

import kz.teethtech.crm.domain.warehouse.entity.StockReserve;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Repository
public interface StockReserveRepository extends JpaRepository<StockReserve, UUID> {
    List<StockReserve> findByOrderId(UUID orderId);
    void deleteByOrderId(UUID orderId);
    List<StockReserve> findByOrderTaskId(UUID orderTaskId);
    java.util.Optional<StockReserve> findByOrderTaskIdAndNomenclatureId(UUID orderTaskId, UUID nomenclatureId);
    void deleteByOrderTaskId(UUID orderTaskId);

    @Query("SELECT COALESCE(SUM(r.reservedQuantity), 0) FROM StockReserve r WHERE r.nomenclatureId = :nomenclatureId")
    BigDecimal getTotalReservedQuantity(@Param("nomenclatureId") UUID nomenclatureId);
}
