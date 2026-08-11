package kz.teethtech.crm.domain.identity.service;

import kz.teethtech.crm.domain.identity.dto.*;
import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.enums.UserStatusEnum;
import kz.teethtech.crm.domain.identity.exception.*;
import kz.teethtech.crm.domain.identity.repository.RoleRepository;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import java.time.ZonedDateTime;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import kz.teethtech.crm.domain.organization.entity.Organization;
import kz.teethtech.crm.infrastructure.tenant.OrganizationContext;
import jakarta.persistence.EntityManager;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;
    private final OrganizationContext organizationContext;
    private final EntityManager entityManager;

    @Value("${app.security.login.max-failed-attempts:5}")
    private int maxFailedLoginAttempts;
    @Value("${app.security.login.lock-minutes:15}")
    private long loginLockMinutes;

    @Transactional
    public List<UUID> createEmployeesBatch(EmployeeBatchCreateRequestDto batchDto) {
        return batchDto.employees().stream()
                .map(this::createUser)
                .toList();
    }

    @Transactional
    public UUID createUser(EmployeeCreateRequestDto dto) {
        if (userRepository.existsByEmail(dto.email())){
            throw new EmailAlreadyExistsException(dto.email());
        }

        User newUser = new User();
        newUser.setOrganization(entityManager.getReference(Organization.class,
                organizationContext.getCurrentOrganizationId()));
        newUser.setEmail(dto.email());
        newUser.setName(dto.fullName());
        newUser.setPhone(dto.phone());
        newUser.setPasswordHash(passwordEncoder.encode(dto.password()));
        newUser.setStatus(UserStatusEnum.ACTIVE);

        // ПРАВКА: Безопасное приведение кода роли к формату в БД (с префиксом ROLE_)
        String targetRoleCode = dto.role().toUpperCase().startsWith("ROLE_")
                ? dto.role().toUpperCase()
                : "ROLE_" + dto.role().toUpperCase();

        Role role = roleRepository.findByCode(targetRoleCode)
                .orElseThrow(() -> new RoleNotFoundException("Роль " + targetRoleCode + " не найдена"));

        newUser.setRoles(new HashSet<>(Set.of(role)));
        return userRepository.save(newUser).getId();
    }

    @Transactional(noRollbackFor = InvalidPasswordException.class)
    public User loginUser(String email, String password) {
        User user = userRepository.findByEmailWithRoles(email)
                .orElseThrow(() -> new UserNotFoundException(email));
        if (user.getStatus() == UserStatusEnum.BLOCKED) {
            throw new AccountUnavailableException("Учетная запись заблокирована");
        }
        if (user.getStatus() == UserStatusEnum.DISMISSED) {
            throw new AccountUnavailableException("Учетная запись отключена");
        }
        ZonedDateTime now = ZonedDateTime.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new AccountUnavailableException("Слишком много попыток входа. Повторите позже");
        }

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() == null ? 1 : user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= maxFailedLoginAttempts) {
                user.setLockedUntil(now.plusMinutes(loginLockMinutes));
                user.setFailedLoginAttempts(0);
            }
            userRepository.save(user);
            throw new InvalidPasswordException();
        }

        if ((user.getFailedLoginAttempts() != null && user.getFailedLoginAttempts() != 0)
                || user.getLockedUntil() != null) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);
        }

        return user;
    }

    @Transactional
    public void updateUser(UUID id, EmployeeUpdateRequestDto dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        if (dto.email() != null && !dto.email().equals(user.getEmail())) {
            if (userRepository.existsByEmail(dto.email())) {
                throw new EmailAlreadyExistsException(dto.email());
            }
            user.setEmail(dto.email());
        }

        if (dto.name() != null) user.setName(dto.name());
        if (dto.phone() != null) user.setPhone(dto.phone());
    }

    @Transactional
    public void changePassword(UUID id, String newPassword) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
    }

    @Transactional
    public void adminUpdateUser(UUID id, EmployeeAdminUpdateRequestDto dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        // ПРАВКА: Приведение обновляемого списка ролей к формату с ROLE_
        List<String> normalizedRoles = dto.roles().stream()
                .map(r -> r.toUpperCase().startsWith("ROLE_") ? r.toUpperCase() : "ROLE_" + r.toUpperCase())
                .distinct()
                .toList();

        List<Role> roles = roleRepository.findAllByCodeIn(normalizedRoles);
        if (roles.size() != normalizedRoles.size()) {
            Set<String> found = roles.stream().map(Role::getCode).collect(Collectors.toSet());
            String missing = normalizedRoles.stream().filter(role -> !found.contains(role))
                    .collect(Collectors.joining(", "));
            throw new RoleNotFoundException(missing);
        }
        user.setRoles(new HashSet<>(roles));
        user.setStatus(UserStatusEnum.valueOf(dto.status().toUpperCase()));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<EmployeeListResponseDto> getAllEmployee() {
        List<User> employees = userRepository.findAllWithRoles();
        if (employees.isEmpty()) {
            return Collections.emptyList();
        }

        List<UUID> userIds = employees.stream().map(User::getId).toList();
        List<EmployeeStatsProjection> statsProjections = orderRepository.getEmployeesStatsBatch(
                userIds, organizationContext.getCurrentOrganizationId());

        Map<UUID, EmployeeStatsDto> statsMap = statsProjections.stream()
                .collect(Collectors.toMap(
                        EmployeeStatsProjection::getEmployeeId,
                        proj -> new EmployeeStatsDto(
                                (int) proj.getTotalTasks(),
                                (int) proj.getCompletedTasks(),
                                (int) proj.getActiveTasks(),
                                (int) proj.getOverdueTasks(),
                                proj.getEarnedMoney(),
                                (int) proj.getUniqueOrdersCount()
                        )
                ));

        return employees.stream().map(user -> {
            List<String> roles = user.getRoles().stream()
                    .map(Role::getCode).toList();

            EmployeeStatsDto stats = statsMap.getOrDefault(
                    user.getId(),
                    new EmployeeStatsDto(0, 0, 0, 0, BigDecimal.ZERO, 0)
            );

            return new EmployeeListResponseDto(
                    user.getId(),
                    user.getName(),
                    roles,
                    user.getStatus(),
                    stats
            );
        }).toList();
    }

    @Transactional
    public void deleteById(UUID id) {
        User user = userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        user.setStatus(UserStatusEnum.BUSY);
        userRepository.delete(user);
    }
}
