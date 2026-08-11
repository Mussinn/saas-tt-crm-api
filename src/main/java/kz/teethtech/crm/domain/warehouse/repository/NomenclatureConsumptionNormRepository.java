package kz.teethtech.crm.domain.warehouse.repository;

import kz.teethtech.crm.domain.warehouse.entity.NomenclatureConsumptionNorm;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NomenclatureConsumptionNormRepository extends JpaRepository<NomenclatureConsumptionNorm, UUID> {
    List<NomenclatureConsumptionNorm> findAllByWorkTypeIdAndMaterialIdOrderByNomenclatureId(
            UUID workTypeId, UUID materialId);

    List<NomenclatureConsumptionNorm> findAllByWorkTypeIdAndMaterialIdInOrderByNomenclatureId(
            UUID workTypeId, java.util.Collection<UUID> materialIds);

    Optional<NomenclatureConsumptionNorm> findByWorkTypeIdAndMaterialIdAndNomenclatureId(
            UUID workTypeId, UUID materialId, UUID nomenclatureId);
}
