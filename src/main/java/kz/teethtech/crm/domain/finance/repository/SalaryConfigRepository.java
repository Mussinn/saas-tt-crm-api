package kz.teethtech.crm.domain.finance.repository;

import kz.teethtech.crm.domain.finance.entity.SalaryConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SalaryConfigRepository extends JpaRepository<SalaryConfig, UUID> {

    @Query("SELECT sc FROM SalaryConfig sc JOIN FETCH sc.user JOIN FETCH sc.paymentType WHERE sc.user.id = :userId")
    Optional<SalaryConfig> findByUserIdWithUser(@Param("userId") UUID userId);
}
