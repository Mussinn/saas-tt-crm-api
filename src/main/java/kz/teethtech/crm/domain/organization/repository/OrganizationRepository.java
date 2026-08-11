package kz.teethtech.crm.domain.organization.repository;

import kz.teethtech.crm.domain.organization.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrganizationRepository extends JpaRepository<Organization, UUID> {
}
