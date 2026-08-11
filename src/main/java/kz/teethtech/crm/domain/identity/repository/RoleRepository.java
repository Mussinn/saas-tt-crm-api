package kz.teethtech.crm.domain.identity.repository;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import kz.teethtech.crm.domain.identity.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {
    Optional<Role> findByCode(@NotBlank(message = "Необходимо выбрать роль сотрудника") String role);

    List<Role> findAllByCodeIn(@NotEmpty(message = "Список ролей не может быть пустым") List<String> roles);

    List<Role> findAllByOrderBySystemManagedDescCodeAsc();

    boolean existsByCode(String code);

    @Query("select count(distinct user.id) from User user join user.roles role where role.id = :roleId")
    long countAssignedUsers(@Param("roleId") UUID roleId);
}
