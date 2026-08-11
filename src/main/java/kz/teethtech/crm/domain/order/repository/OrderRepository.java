package kz.teethtech.crm.domain.order.repository;

import kz.teethtech.crm.domain.analytics.dto.MaterialShareProjection;
import kz.teethtech.crm.domain.analytics.dto.StageLoadProjection;
import kz.teethtech.crm.domain.identity.dto.EmployeeStatsProjection;
import kz.teethtech.crm.domain.order.entity.Order;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Range;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id and o.deletedAt is null")
    Optional<Order> findForCompletionUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o FROM Order o
        JOIN FETCH o.patientCard pc
        JOIN FETCH pc.clinic
        WHERE o.id = :id AND o.deletedAt IS NULL
    """)
    Optional<Order> findForBillingUpdate(@Param("id") UUID id);

    @Query("""
        SELECT o FROM Order o
        WHERE o.deletedAt IS NULL
          AND o.totalAmount > (
              SELECT COALESCE(SUM(i.amount), 0)
              FROM Invoice i
              WHERE i.order = o AND i.status NOT IN :cancelledStatuses
          )
        ORDER BY o.createdAt DESC
    """)
    org.springframework.data.domain.Page<Order> findPendingInvoicing(
            @Param("cancelledStatuses") List<String> cancelledStatuses,
            org.springframework.data.domain.Pageable pageable
    );

    @Query(value = "SELECT COUNT(*) FROM t_orders WHERE organization_id = :organizationId AND is_active = true AND deleted_at IS NULL", nativeQuery = true)
    long countInProgressOrders(@Param("organizationId") UUID organizationId);

    @Query(value = "SELECT COUNT(*) FROM t_orders WHERE organization_id = :organizationId AND is_active = true AND deadline < CURRENT_DATE AND deleted_at IS NULL", nativeQuery = true)
    long countOverdueOrders(@Param("organizationId") UUID organizationId);

    Slice<Order> findByActiveTrue(Pageable pageable);

    @Query(value = "SELECT COALESCE(AVG(EXTRACT(DAY FROM (updated_at - created_at))), 0.0) " +
            "FROM t_orders WHERE organization_id = :organizationId AND is_active = false AND updated_at >= DATE_TRUNC('month', CURRENT_DATE) AND deleted_at IS NULL",
            nativeQuery = true)
    double getAverageCompletionDaysThisMonth(@Param("organizationId") UUID organizationId);

    @Query("SELECT COUNT(o), SUM(o.totalAmount), SUM(o.paidAmount) " +
            "FROM Order o WHERE o.patientCard.clinic.id = :clinicId")
    Object[] getClinicFinancialSummary(@Param("clinicId") UUID clinicId);

    Slice<Order> findByPatientCardClinicId(UUID clinicId, Pageable pageable);

    @Query(value = """
        SELECT 
            -- 1. Базовые счетчики заказов
            COUNT(CASE WHEN o.is_active = true THEN 1 END) as inProgress,
            COUNT(CASE WHEN o.is_active = true AND o.deadline < CURRENT_DATE THEN 1 END) as overdue,
            COALESCE(AVG(CASE WHEN o.is_active = false AND o.updated_at >= date_trunc('month', CURRENT_DATE) 
                              THEN EXTRACT(DAY FROM (o.updated_at - o.created_at)) END), 0.0) as avgDays,
            
            -- 2. Финансовые и статусные карточки за текущий месяц
            COUNT(CASE WHEN o.is_active = false AND o.updated_at >= date_trunc('month', CURRENT_DATE) THEN 1 END) as completedThisMonth,
            COUNT(CASE WHEN o.updated_at >= date_trunc('month', CURRENT_DATE) AND o.paid_amount >= o.total_amount AND o.total_amount > 0 THEN 1 END) as paidOrdersCount,
            COUNT(CASE WHEN o.updated_at >= date_trunc('month', CURRENT_DATE) AND o.paid_amount < o.total_amount THEN 1 END) as unpaidOrdersCount,
            COUNT(CASE WHEN o.updated_at >= date_trunc('month', CURRENT_DATE) THEN 1 END) as totalOrdersCount
        FROM t_orders o
        WHERE o.deleted_at IS NULL AND o.organization_id = :organizationId
    """, nativeQuery = true)
    Map<String, Object> getBaseAnalyticsMetrics(@Param("organizationId") UUID organizationId);


    @Query(value = """
        SELECT 
            os.name as statusName, 
            COUNT(ot.id) as orderCount
        FROM t_order_statuses os
        LEFT JOIN t_order_tasks ot ON ot.status_id = os.id AND ot.deleted_at IS NULL AND ot.organization_id = :organizationId
        LEFT JOIN t_orders o ON ot.order_id = o.id AND o.is_active = true AND o.deleted_at IS NULL AND o.organization_id = :organizationId
        WHERE os.organization_id = :organizationId
        GROUP BY os.id, os.name, os.sort_order
        ORDER BY os.sort_order ASC
    """, nativeQuery = true)
    List<StageLoadProjection> getStageLoads(@Param("organizationId") UUID organizationId);

    @Query(value = """
        SELECT 
            m.name as materialName, 
            COUNT(ot.id) as usageCount
        FROM t_materials m
        JOIN t_order_task_materials otm ON otm.material_id = m.id
        JOIN t_order_tasks ot ON ot.id = otm.order_task_id AND ot.deleted_at IS NULL
        JOIN t_orders o ON ot.order_id = o.id AND o.updated_at >= date_trunc('month', CURRENT_DATE) AND o.deleted_at IS NULL
        WHERE m.deleted_at IS NULL AND m.organization_id = :organizationId
          AND ot.organization_id = :organizationId AND o.organization_id = :organizationId
        GROUP BY m.id, m.name
        ORDER BY usageCount DESC
    """, nativeQuery = true)
    List<MaterialShareProjection> getMaterialShares(@Param("organizationId") UUID organizationId);

//    @Query(value = """
//    SELECT
//        ot.dental_technician_id as employeeId,
//        COUNT(ot.id) as totalTasks,
//        COUNT(CASE WHEN os.code = 'COMPLETED' THEN 1 END) as completedTasks,
//        COUNT(CASE WHEN o.is_active = true AND os.code != 'COMPLETED' THEN 1 END) as activeTasks
//    FROM t_order_tasks ot
//    JOIN t_orders o ON ot.order_id = o.id AND o.deleted_at IS NULL
//    JOIN t_order_statuses os ON ot.status_id = os.id
//    WHERE ot.dental_technician_id IN :userIds AND ot.deleted_at IS NULL
//    GROUP BY ot.dental_technician_id
//""", nativeQuery = true)
//    List<EmployeeStatsProjection> getEmployeesStatsBatch(@Param("userIds") List<UUID> userIds);


    @Query(value = """
    SELECT 
        ot.dental_technician_id as employeeId,
        COUNT(ot.id) as totalTasks,
        COUNT(CASE WHEN os.is_terminal = true THEN 1 END) as completedTasks,
        COUNT(CASE WHEN o.is_active = true AND os.is_terminal = false THEN 1 END) as activeTasks,
        
        COUNT(CASE WHEN o.is_active = true AND o.deadline < CURRENT_DATE THEN 1 END) as overdueTasks,
        
        COALESCE(SUM(CASE WHEN os.is_terminal = true THEN ot.total_task ELSE 0 END), 0.0) as earnedMoney,
        
        COUNT(DISTINCT ot.order_id) as uniqueOrdersCount
    FROM t_order_tasks ot
    JOIN t_orders o ON ot.order_id = o.id AND o.deleted_at IS NULL
    JOIN t_order_statuses os ON ot.status_id = os.id
    WHERE ot.dental_technician_id IN :userIds AND ot.deleted_at IS NULL
      AND ot.organization_id = :organizationId AND o.organization_id = :organizationId
    GROUP BY ot.dental_technician_id
""", nativeQuery = true)
    List<EmployeeStatsProjection> getEmployeesStatsBatch(@Param("userIds") List<UUID> userIds,
                                                          @Param("organizationId") UUID organizationId);

    @Query("""
        SELECT COUNT(t) > 0 
        FROM OrderTask t 
        WHERE t.order.id = :orderId 
          AND t.status.terminal = false
          AND t.deletedAt IS NULL
    """)
    boolean hasUnfinishedTasks(@Param("orderId") UUID orderId);

    @Query("""
        SELECT COUNT(t) > 0
        FROM OrderTask t
        WHERE t.order.id = :orderId
          AND t.materialsFinalizedAt IS NULL
          AND t.deletedAt IS NULL
    """)
    boolean hasTasksWithoutFinalizedMaterials(@Param("orderId") UUID orderId);

    @Query("""
        SELECT DISTINCT o FROM Order o
        LEFT JOIN FETCH o.patientCard pc
        LEFT JOIN FETCH pc.clinic c
        LEFT JOIN FETCH o.tasks t
        LEFT JOIN FETCH t.workType
        WHERE o.active = true AND o.deletedAt IS NULL
    """)
    Slice<Order> findAllActiveWithRelations(Pageable pageable);

    // Для выборки одного заказа за 1 запрос
    @Query("""
        SELECT DISTINCT o FROM Order o
        LEFT JOIN FETCH o.patientCard pc
        LEFT JOIN FETCH pc.clinic c
        LEFT JOIN FETCH o.tasks t
        LEFT JOIN FETCH t.workType
        WHERE o.id = :id AND o.deletedAt IS NULL
    """)
    Optional<Order> findByIdWithRelations(@Param("id") UUID id);

    @Query("""
        SELECT DISTINCT o FROM Order o
        JOIN FETCH o.patientCard patient
        JOIN FETCH patient.clinic clinic
        JOIN FETCH o.doctorCard doctor
        JOIN FETCH o.tasks task
        JOIN FETCH task.workType
        WHERE o.active = false
          AND o.completedAt IS NOT NULL
          AND o.completedAt >= :startDate
          AND o.completedAt <= :endDate
          AND (:clinicId IS NULL OR clinic.id = :clinicId)
          AND task.deletedAt IS NULL
          AND o.deletedAt IS NULL
        ORDER BY clinic.name ASC, o.completedAt ASC, o.orderNumber ASC
    """)
    List<Order> findClosedForCompletedWorkAct(
            @Param("startDate") OffsetDateTime startDate,
            @Param("endDate") OffsetDateTime endDate,
            @Param("clinicId") UUID clinicId
    );

    @Query("""
        SELECT DISTINCT o FROM Order o
        JOIN FETCH o.patientCard patient
        JOIN FETCH patient.clinic clinic
        JOIN FETCH o.doctorCard doctor
        JOIN FETCH o.tasks task
        JOIN FETCH task.workType
        WHERE o.id IN :orderIds
          AND o.active = false
          AND o.completedAt IS NOT NULL
          AND task.deletedAt IS NULL
          AND o.deletedAt IS NULL
        ORDER BY clinic.name ASC, o.completedAt ASC, o.orderNumber ASC
    """)
    List<Order> findClosedForCompletedWorkActPreview(@Param("orderIds") List<UUID> orderIds);
}
