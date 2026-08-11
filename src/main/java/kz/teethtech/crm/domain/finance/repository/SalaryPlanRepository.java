package kz.teethtech.crm.domain.finance.repository;

import kz.teethtech.crm.domain.finance.entity.SalaryPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface SalaryPlanRepository extends JpaRepository<SalaryPlan, UUID> {
    Optional<SalaryPlan> findByUserIdAndDeletedAtIsNull(UUID userId);
    @Query("""
        select p from SalaryPlan p
        where p.user.id = :userId and p.active = true and p.deletedAt is null
          and p.effectiveFrom <= :date
          and (p.effectiveTo is null or p.effectiveTo >= :date)
        """)
    Optional<SalaryPlan> findEffective(@Param("userId") UUID userId, @Param("date") LocalDate date);
}
