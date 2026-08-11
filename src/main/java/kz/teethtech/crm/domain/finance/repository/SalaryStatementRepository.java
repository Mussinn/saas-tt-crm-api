package kz.teethtech.crm.domain.finance.repository;

import kz.teethtech.crm.domain.finance.entity.SalaryStatement;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SalaryStatementRepository extends JpaRepository<SalaryStatement, UUID> {

    /**
     * Поиск ведомости по ID с жадной загрузкой сотрудника (Fetch Join).
     */
//    @Query("""
//        SELECT s FROM SalaryStatement s
//        JOIN FETCH s.employee
//        WHERE s.id = :id AND s.deletedAt IS NULL
//    """)
//    Optional<SalaryStatement> findByIdWithEmployee(@Param("id") UUID id);

    /**
     * Пагинированный список всех ведомостей с загрузкой сотрудника.
     */
    @Query("""
        SELECT s FROM SalaryStatement s
        JOIN FETCH s.employee
        WHERE s.deletedAt IS NULL
    """)
    Slice<SalaryStatement> findAllWithEmployee(Pageable pageable);

    /**
     * Поиск ведомостей за период для финансового отчёта лаборатории.
     */
    @Query("""
        SELECT s FROM SalaryStatement s
        JOIN FETCH s.employee
        JOIN FETCH s.paymentType
        JOIN FETCH s.status status
        WHERE s.startDate >= :startDate
          AND s.endDate <= :endDate
          AND status.marksPaid = true
          AND s.deletedAt IS NULL
    """)
    List<SalaryStatement> findByPeriod(
            @Param("startDate") ZonedDateTime startDate,
            @Param("endDate") ZonedDateTime endDate
    );

    /**
     * Поиск всех ведомостей конкретного сотрудника с поддержкой пагинации.
     */
    @Query("""
        SELECT s FROM SalaryStatement s
        JOIN FETCH s.employee
        WHERE s.employee.id = :employeeId 
          AND s.deletedAt IS NULL
    """)
    Slice<SalaryStatement> findByEmployeeId(@Param("employeeId") UUID employeeId, Pageable pageable);

    // FETCH JOIN для списка (избегаем N+1 при обращении к employee)
    @Query("SELECT s FROM SalaryStatement s JOIN FETCH s.employee JOIN FETCH s.paymentType JOIN FETCH s.status WHERE s.startDate >= :start AND s.endDate <= :end")
    List<SalaryStatement> findByPeriodWithEmployee(@Param("start") ZonedDateTime start, @Param("end") ZonedDateTime end);

    // FETCH JOIN для детального просмотра
    @Query("SELECT s FROM SalaryStatement s JOIN FETCH s.employee JOIN FETCH s.paymentType JOIN FETCH s.status WHERE s.id = :id")
    Optional<SalaryStatement> findByIdWithEmployee(@Param("id") UUID id);

    @Query("""
        select s from SalaryStatement s join s.status status
        where s.employee.id = :employeeId and s.endDate < :before
          and s.deletedAt is null and status.marksPaid = true
        order by s.endDate desc
        """)
    List<SalaryStatement> findPaidBefore(@Param("employeeId") UUID employeeId,
                                         @Param("before") ZonedDateTime before, Pageable pageable);

    @Query("""
        select count(s) > 0 from SalaryStatement s
        where s.employee.id = :employeeId and s.deletedAt is null
          and s.startDate <= :end and s.endDate >= :start
        """)
    boolean existsOverlapping(@Param("employeeId") UUID employeeId,
                              @Param("start") ZonedDateTime start,
                              @Param("end") ZonedDateTime end);
}
