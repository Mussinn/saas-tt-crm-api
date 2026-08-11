package kz.teethtech.crm.domain.integration.repository;

import kz.teethtech.crm.domain.integration.entity.IntegrationApiKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationApiKeyRepository extends JpaRepository<IntegrationApiKey, UUID> {
    Optional<IntegrationApiKey> findByKeyHashAndActiveTrueAndRevokedAtIsNull(String keyHash);
    List<IntegrationApiKey> findAllByOrderByCreatedAtDesc();
}
