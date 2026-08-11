package kz.teethtech.crm.domain.warehouse.repository;

import jakarta.persistence.LockModeType;
import kz.teethtech.crm.domain.warehouse.entity.StockLot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface StockLotRepository extends JpaRepository<StockLot, UUID> {
    java.util.Optional<StockLot> findFirstByReceiptId(UUID receiptId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select lot from StockLot lot
        where lot.nomenclature.id = :nomenclatureId and lot.remainingQuantity > :zero
        order by case when lot.expiresAt is null then 1 else 0 end, lot.expiresAt, lot.createdAt
        """)
    List<StockLot> lockAvailableFefo(@Param("nomenclatureId") UUID nomenclatureId,
                                     @Param("zero") BigDecimal zero);
}
