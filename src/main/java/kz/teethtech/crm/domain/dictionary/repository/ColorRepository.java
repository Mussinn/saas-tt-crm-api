package kz.teethtech.crm.domain.dictionary.repository;

import kz.teethtech.crm.domain.dictionary.entity.Color;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface ColorRepository extends JpaRepository<Color, UUID> {
    List<Color> findAllByIsActiveTrue();
    boolean existsByCode(String code);

    @Query("""
        select color
        from Color color
        where color.isActive = true
          and color.deletedAt is null
          and (
            lower(color.code) like concat('%', :query, '%')
            or lower(coalesce(color.name, '')) like concat('%', :query, '%')
          )
        order by color.code
        """)
    Slice<Color> searchActive(@Param("query") String query, Pageable pageable);
}
