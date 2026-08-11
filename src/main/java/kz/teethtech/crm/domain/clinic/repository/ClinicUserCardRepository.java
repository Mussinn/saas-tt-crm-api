package kz.teethtech.crm.domain.clinic.repository;

import jakarta.validation.constraints.NotBlank;
import kz.teethtech.crm.domain.clinic.entity.ClinicUserCard;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ClinicUserCardRepository extends JpaRepository<ClinicUserCard, UUID> {

    // Вариант 1: Для одного значения role
    Slice<ClinicUserCard> findByClinicIdAndRole(UUID clinicId, String role, Pageable pageable);
    // Вариант 2: Для нескольких значений role
    List<ClinicUserCard> findByClinicIdAndRoleIn(UUID clinicId, List<String> roles);

    // Вариант 3: С мягким удалением (если SoftDeleteBaseEntity добавляет фильтр)
    List<ClinicUserCard> findByClinicIdAndRoleAndDeletedAtIsNull(UUID clinicId, String role);

    List<ClinicUserCard> findByClinicIdAndRole(UUID clinicId, String role);

    // Для получения всех врачей клиники
    default List<ClinicUserCard> findDoctorsByClinicId(UUID clinicId) {
        return findByClinicIdAndRole(clinicId, "doctor");
    }

    // Для получения всех пациентов клиники
    default List<ClinicUserCard> findPatientsByClinicId(UUID clinicId) {
        return findByClinicIdAndRole(clinicId, "patient");
    }

    // Если нужно проверить существование
    boolean existsByClinicIdAndFullNameAndRoleAndDeletedAtIsNull(UUID clinicId, String fullName, String role);

    Optional<ClinicUserCard> findByIdAndDeletedAtIsNull(UUID id);

    Optional<ClinicUserCard> findByFullNameAndRoleAndClinicId(String fullName, String role, UUID clinic_id);

    @Query("""
        select card
        from ClinicUserCard card
        where card.clinic.id = :clinicId
          and card.role = :role
          and card.deletedAt is null
          and lower(card.fullName) like concat('%', :query, '%')
        order by card.fullName
        """)
    Slice<ClinicUserCard> searchActive(@Param("clinicId") UUID clinicId,
                                       @Param("role") String role,
                                       @Param("query") String query,
                                       Pageable pageable);

    @Query("""
        select card
        from ClinicUserCard card
        where card.clinic.id = :clinicId
          and card.role = :role
          and card.deletedAt is null
          and lower(trim(card.fullName)) = lower(trim(:fullName))
        """)
    Optional<ClinicUserCard> findActiveByNormalizedFullName(@Param("clinicId") UUID clinicId,
                                                            @Param("role") String role,
                                                            @Param("fullName") String fullName);
}
