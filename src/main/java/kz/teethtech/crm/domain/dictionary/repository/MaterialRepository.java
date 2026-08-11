package kz.teethtech.crm.domain.dictionary.repository;

import kz.teethtech.crm.domain.dictionary.entity.Material;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface MaterialRepository extends JpaRepository<Material, UUID> {
    List<Material> findByIsActiveTrue(); // Только доступные на складе/в работе материалы

    List<Material> findAllByIsActiveTrue();

    List<Material> findAllByIdInAndIsActiveTrueAndDeletedAtIsNull(java.util.Collection<UUID> ids);

    boolean existsByName(String name);

    @EntityGraph(attributePaths = "nomenclature")
    @Query("""
        select material
        from Material material
        left join material.nomenclature nomenclature
        where material.isActive = true
          and material.deletedAt is null
          and (
            lower(material.name) like concat('%', :query, '%')
            or lower(coalesce(nomenclature.code, '')) like concat('%', :query, '%')
          )
        order by material.name
        """)
    Slice<Material> searchActive(@Param("query") String query, Pageable pageable);
}
