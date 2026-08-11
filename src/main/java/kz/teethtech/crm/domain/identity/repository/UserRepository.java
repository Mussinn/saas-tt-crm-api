package kz.teethtech.crm.domain.identity.repository;

import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.enums.UserStatusEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.roles JOIN FETCH u.organization WHERE u.id = :id AND u.deletedAt IS NULL")
    Optional<User> findByIdWithRoles(@Param("id") UUID id);

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.roles WHERE u.deletedAt IS NULL")
    List<User> findAllWithRoles();

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.roles WHERE u.email = :email AND u.deletedAt IS NULL")
    Optional<User> findByEmailWithRoles(@Param("email") String email);

    List<User> findByRoles_CodeAndStatus(String roleCode, UserStatusEnum status);

    boolean existsByEmail(String email);

    Optional<User> findByIdAndDeletedAtIsNull(UUID id);

    Optional<User> findByEmail(String email);

    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.code = :roleCode")
    List<User> findByRoles_Code(@Param("roleCode") String roleCode);
    
    Optional<User> findByName(String name);

    // UserRepository.java
    @Query("SELECT u, COUNT(t.id) as taskCount FROM User u " +
            "LEFT JOIN u.assignedTasks t ON t.status.terminal = false AND t.deletedAt IS NULL " +
            "WHERE EXISTS (SELECT r FROM u.roles r WHERE r.code = :roleCode) " +
            "GROUP BY u.id")
    List<Object[]> findUsersWithActiveTaskCountByRole(@Param("roleCode") String roleCode);

}
