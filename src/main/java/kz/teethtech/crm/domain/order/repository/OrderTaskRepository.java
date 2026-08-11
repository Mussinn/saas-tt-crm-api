package kz.teethtech.crm.domain.order.repository;

import kz.teethtech.crm.domain.order.dto.EmployeeLoadView;
import kz.teethtech.crm.domain.order.dto.EmployeeCalendarTaskDto;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param; // <-- ПРАВИЛЬНЫЙ ИМПОРТ

import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderTaskRepository extends JpaRepository<OrderTask, UUID> {

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM OrderTask t JOIN FETCH t.order JOIN FETCH t.status JOIN FETCH t.workType WHERE t.id = :taskId AND t.deletedAt IS NULL")
    Optional<OrderTask> findByIdForWorkflowUpdate(@Param("taskId") UUID taskId);

    boolean existsByIdAndDentalTechnician_IdAndDeletedAtIsNull(UUID taskId, UUID userId);

    @Query("""
        SELECT new kz.teethtech.crm.domain.order.dto.EmployeeCalendarTaskDto(
            t.id,
            o.id,
            o.orderNumber,
            o.deadline,
            patient.fullName,
            clinic.name,
            workType.name,
            workType.code,
            status.name,
            status.code,
            status.colorHex,
            t.quantity
        )
        FROM OrderTask t
        JOIN t.order o
        JOIN o.patientCard patient
        JOIN patient.clinic clinic
        JOIN t.workType workType
        JOIN t.status status
        WHERE t.dentalTechnician.id = :employeeId
          AND o.deadline >= :dateFrom
          AND o.deadline < :dateTo
          AND t.deletedAt IS NULL
          AND o.deletedAt IS NULL
        ORDER BY o.deadline, o.orderNumber, t.id
    """)
    List<EmployeeCalendarTaskDto> findEmployeeCalendarTasks(
            @Param("employeeId") UUID employeeId,
            @Param("dateFrom") LocalDate dateFrom,
            @Param("dateTo") LocalDate dateTo
    );

    @Query("""
            SELECT u.id AS employeeId, COUNT(t.id) AS taskCount
            FROM User u
            LEFT JOIN u.assignedTasks t ON t.deletedAt IS NULL
                AND t.status.terminal = false
                AND t.status.review = false
            WHERE u.id IN :employeeIds
            GROUP BY u.id
            """)
    List<EmployeeLoadView> getLoadForEmployees(@Param("employeeIds") List<UUID> employeeIds);

    @Deprecated
    default List<EmployeeLoadView> getLoadForEmployees(List<UUID> employeeIds, List<String> ignoredStatuses) {
        return getLoadForEmployees(employeeIds);
    }

    @Query("SELECT ot FROM OrderTask ot " +
            "JOIN FETCH ot.status " +
            "JOIN FETCH ot.workType " +
            "LEFT JOIN FETCH ot.materials " +
            "JOIN FETCH ot.color " +
            "WHERE ot.order.id = :orderId AND ot.deletedAt IS NULL")
    List<OrderTask> findByOrderIdWithRelations(@Param("orderId") UUID orderId);

    @Query("SELECT ot FROM OrderTask ot " +
            "JOIN FETCH ot.status " +
            "JOIN FETCH ot.workType " +
            "WHERE ot.id = :taskId AND ot.deletedAt IS NULL")
    Optional<OrderTask> findByIdWithWorkflowRelations(@Param("taskId") UUID taskId);

    @Query("""
    SELECT DISTINCT t FROM OrderTask t
    LEFT JOIN FETCH t.order o
    LEFT JOIN FETCH o.patientCard
    LEFT JOIN FETCH o.doctorCard dc
    LEFT JOIN FETCH dc.clinic
    LEFT JOIN FETCH t.workType
    LEFT JOIN FETCH t.materials
    LEFT JOIN FETCH t.color
    LEFT JOIN FETCH t.status
    LEFT JOIN FETCH t.dentalTechnician
    WHERE t.deletedAt IS NULL
""")
    List<OrderTask> findAllWithRelations();

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT t FROM OrderTask t
        LEFT JOIN FETCH t.order o
        LEFT JOIN FETCH t.workType w
        WHERE t.dentalTechnician.id = :employeeId
          AND t.status.terminal = true
          AND t.salaryStatement IS NULL
          AND t.updatedAt >= :startDate AND t.updatedAt <= :endDate
          AND t.deletedAt IS NULL
    """)
    List<OrderTask> findUnpaidCompletedTasksByEmployeeAndPeriod(
            @Param("employeeId") UUID employeeId,
            @Param("startDate") ZonedDateTime startDate,
            @Param("endDate") ZonedDateTime endDate
    );

    @Query("""
        SELECT t FROM OrderTask t
        WHERE t.updatedAt >= :startDate AND t.updatedAt <= :endDate
          AND t.status.terminal = true
          AND t.deletedAt IS NULL
    """)
    List<OrderTask> findCompletedTasksByPeriod(
            @Param("startDate") ZonedDateTime startDate,
            @Param("endDate") ZonedDateTime endDate
    );

    @Query("""
        SELECT DISTINCT t FROM OrderTask t
        LEFT JOIN FETCH t.order o
        LEFT JOIN FETCH o.patientCard patient
        LEFT JOIN FETCH patient.clinic
        LEFT JOIN FETCH t.workType
        LEFT JOIN FETCH t.status
        LEFT JOIN FETCH t.dentalTechnician
        LEFT JOIN FETCH t.salaryStatement
        WHERE t.updatedAt >= :startDate AND t.updatedAt <= :endDate
          AND t.status.terminal = true
          AND t.deletedAt IS NULL
    """)
    List<OrderTask> findCompletedTasksByPeriodWithAccountingRelations(
            @Param("startDate") ZonedDateTime startDate,
            @Param("endDate") ZonedDateTime endDate
    );

    @Query("""
        SELECT DISTINCT t FROM OrderTask t
        LEFT JOIN FETCH t.order o
        LEFT JOIN FETCH o.patientCard
        LEFT JOIN FETCH o.doctorCard dc
        LEFT JOIN FETCH dc.clinic
        LEFT JOIN FETCH t.workType
        LEFT JOIN FETCH t.materials
        LEFT JOIN FETCH t.color
        LEFT JOIN FETCH t.status
        LEFT JOIN FETCH t.dentalTechnician
        WHERE t.deletedAt IS NULL 
          AND t.status.terminal = false
    """)
    List<OrderTask> findAllActiveWithRelations();

    @Query("""
        SELECT COUNT(t) FROM OrderTask t 
        WHERE t.deletedAt IS NULL 
          AND t.status.terminal = true
    """)
    long countCompletedTasks();

    @Query("""
        SELECT DISTINCT t FROM OrderTask t
        LEFT JOIN FETCH t.order o
        LEFT JOIN FETCH o.patientCard
        LEFT JOIN FETCH o.doctorCard dc
        LEFT JOIN FETCH t.workType
        LEFT JOIN FETCH t.dentalTechnician
        WHERE t.deletedAt IS NULL 
          AND t.status.terminal = true
        ORDER BY t.updatedAt DESC
    """)
    List<OrderTask> findRecentCompletedWithRelations(Pageable pageable);


    // Массовая отвязка задач при удалении ведомости
    @Modifying
    @Query("UPDATE OrderTask t SET t.salaryStatement = null, t.salaryEarnedAmount = null WHERE t.salaryStatement.id = :statementId")
    void releaseTasksFromStatement(@Param("statementId") UUID statementId);

    @Query("SELECT t FROM OrderTask t LEFT JOIN FETCH t.order LEFT JOIN FETCH t.workType WHERE t.salaryStatement.id = :statementId")
    List<OrderTask> findBySalaryStatementId(@Param("statementId") UUID statementId);
}
