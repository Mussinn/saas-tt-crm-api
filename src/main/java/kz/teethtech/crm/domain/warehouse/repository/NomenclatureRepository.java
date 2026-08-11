package kz.teethtech.crm.domain.warehouse.repository;

import io.lettuce.core.dynamic.annotation.Param;
import kz.teethtech.crm.domain.warehouse.dto.NomenclatureDto;
import kz.teethtech.crm.domain.warehouse.entity.Nomenclature;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NomenclatureRepository extends JpaRepository<Nomenclature, UUID> {
    List<Nomenclature> findAllByActiveTrue();

    @Query("""
        SELECT new kz.teethtech.crm.domain.warehouse.dto.NomenclatureDto(
            n.id, 
            n.code, 
            n.name, 
            n.unit, 
            n.minStockLevel, 
            n.active, 
            COALESCE(sb.quantity, 0)
        )
        FROM Nomenclature n
        LEFT JOIN StockBalance sb ON sb.nomenclature.id = n.id
        WHERE (:activeOnly = false OR n.active = true)
    """)
    Slice<NomenclatureDto> findAllAsDto(@Param("activeOnly") boolean activeOnly, Pageable pageable);

    @Query("""
        SELECT new kz.teethtech.crm.domain.warehouse.dto.NomenclatureDto(
            n.id, 
            n.code, 
            n.name, 
            n.unit, 
            n.minStockLevel, 
            n.active, 
            COALESCE(sb.quantity, 0)
        )
        FROM Nomenclature n
        LEFT JOIN StockBalance sb ON sb.nomenclature.id = n.id
        WHERE n.id = :id
    """)
    Optional<NomenclatureDto> findDtoById(@Param("id") UUID id);
}