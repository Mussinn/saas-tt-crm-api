package kz.teethtech.crm.domain.integration.repository;

import kz.teethtech.crm.domain.integration.entity.IntegrationSource;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IntegrationSourceRepository extends JpaRepository<IntegrationSource, String> {
    Optional<IntegrationSource> findByCodeAndActiveTrue(String code);
    List<IntegrationSource> findAllByOrderByNameAsc();
}
