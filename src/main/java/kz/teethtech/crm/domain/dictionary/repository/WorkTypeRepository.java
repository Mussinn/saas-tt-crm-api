package kz.teethtech.crm.domain.dictionary.repository;

import jakarta.validation.constraints.NotNull;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkTypeRepository extends JpaRepository<WorkType, UUID> {
    List<WorkType> findAllByIsActiveTrue();
    boolean existsByName(String name);
    boolean existsByCode(String code);

    Optional<WorkType> findByIdAndDeletedAtIsNull(@NotNull(message = "Тип работы обязателен") UUID uuid);

    @Query("""
        select workType
        from WorkType workType
        where workType.isActive = true
          and workType.deletedAt is null
          and (
            lower(workType.name) like concat('%', :query, '%')
            or lower(workType.code) like concat('%', :query, '%')
          )
        order by workType.name
        """)
    Slice<WorkType> searchActive(@Param("query") String query, Pageable pageable);
}
