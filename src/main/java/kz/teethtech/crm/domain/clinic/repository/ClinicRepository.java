package kz.teethtech.crm.domain.clinic.repository;

import io.lettuce.core.dynamic.annotation.Param;
import kz.teethtech.crm.domain.clinic.dto.ClinicOrdersCountView;
import kz.teethtech.crm.domain.clinic.entity.Clinic;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClinicRepository extends JpaRepository<Clinic, UUID> {

    // Поиск клиники по БИН (удобно при регистрации или проверке контрагента)
    Optional<Clinic> findByBin(String bin);

    // Поиск клиники по email (например, для отправки уведомлений или авторизации)
    Optional<Clinic> findByEmail(String email);

    Slice<Clinic> findByNameContainingIgnoreCase(String name, Pageable pageable);

    // Проверка, существует ли уже клиника с таким БИН (чтобы избежать дубликатов)
    boolean existsByBin(String bin);

    Optional<Clinic> findByIdAndDeletedAtIsNull(UUID id);

    @Query("""
        SELECT 
            COUNT(o) as totalOrders,
            SUM(CASE WHEN o.active = true THEN 1 ELSE 0 END) as activeOrders,
            SUM(CASE WHEN o.active = false THEN 1 ELSE 0 END) as completedOrders
        FROM Order o 
        WHERE o.patientCard.clinic.id = :clinicId
    """)
    ClinicOrdersCountView countOrdersByClinicId(@Param("clinicId") UUID clinicId);

    Slice<Clinic> findAllBy(Pageable pageable);


    @Query(value = """
    SELECT 
        c.clinic_id as clinicId, 
        COUNT(o.id) as totalOrders, 
        COUNT(CASE WHEN o.is_active = true THEN 1 END) as activeOrders 
    FROM t_orders o 
    JOIN t_clinic_user_cards c ON o.patient_card_id = c.id 
    WHERE c.clinic_id IN :clinicIds 
    GROUP BY c.clinic_id
        """, nativeQuery = true)
    List<ClinicOrdersCountView> countOrdersByClinicIds(@Param("clinicIds") List<UUID> clinicIds);
}