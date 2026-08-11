package kz.teethtech.crm.domain.finance.repository;

import kz.teethtech.crm.domain.finance.entity.SalaryAccrual;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

public interface SalaryAccrualRepository extends JpaRepository<SalaryAccrual, UUID> {
    @Query("""
        select a from SalaryAccrual a
        join fetch a.status
        join fetch a.orderTask t
        left join fetch t.workType
        where a.employee.id = :employeeId
          and a.earnedAt >= :start and a.earnedAt <= :end
        order by a.earnedAt asc
        """)
    List<SalaryAccrual> findForEmployeePeriod(@Param("employeeId") UUID employeeId,
                                              @Param("start") ZonedDateTime start,
                                              @Param("end") ZonedDateTime end);

    @Query("""
        select a from SalaryAccrual a
        join fetch a.status
        join fetch a.orderTask t
        left join fetch t.workType
        where a.employee.id = :employeeId and a.salaryStatement is null
          and a.earnedAt >= :start and a.earnedAt <= :end
        order by a.earnedAt asc
        """)
    List<SalaryAccrual> findUnassignedForEmployeePeriod(@Param("employeeId") UUID employeeId,
                                                        @Param("start") ZonedDateTime start,
                                                        @Param("end") ZonedDateTime end);
}
