package kz.teethtech.crm.domain.identity.service;

import kz.teethtech.crm.domain.identity.dto.*;
import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.enums.UserStatusEnum;
import kz.teethtech.crm.domain.identity.exception.*;
import kz.teethtech.crm.domain.identity.repository.RoleRepository;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.order.dto.EmployeeLoadView;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import kz.teethtech.crm.infrastructure.tenant.OrganizationContext;
import jakarta.persistence.EntityManager;
import kz.teethtech.crm.domain.organization.entity.Organization;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdentityServicesTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private OrderTaskRepository orderTaskRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private OrganizationContext organizationContext;
    @Mock private EntityManager entityManager;

    @InjectMocks private UserService userService;
    @InjectMocks private TaskAssignmentService taskAssignmentService;

    @Test
    void createUserEncodesPasswordAndAssignsRole() {
        UUID organizationId = UUID.randomUUID();
        when(organizationContext.getCurrentOrganizationId()).thenReturn(organizationId);
        when(entityManager.getReference(Organization.class, organizationId)).thenReturn(new Organization());
        when(userRepository.existsByEmail("a@test.com")).thenReturn(false);
        when(passwordEncoder.encode("secret")).thenReturn("hash");
        Role role = new Role();
        role.setCode("ROLE_ADMIN");
        when(roleRepository.findByCode("ROLE_ADMIN")).thenReturn(Optional.of(role));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        UUID id = userService.createUser(new EmployeeCreateRequestDto(
                "Admin", "a@test.com", "+77001112233", "ADMIN", "secret"));
        assertThat(id).isNotNull();
    }

    @Test
    void createUserWithRolePrefixAndDuplicateEmail() {
        when(userRepository.existsByEmail("dup@test.com")).thenReturn(true);
        assertThatThrownBy(() -> userService.createUser(new EmployeeCreateRequestDto(
                "A", "dup@test.com", null, "ROLE_ADMIN", "x")))
                .isInstanceOf(EmailAlreadyExistsException.class);

        when(userRepository.existsByEmail("b@test.com")).thenReturn(false);
        UUID organizationId = UUID.randomUUID();
        when(organizationContext.getCurrentOrganizationId()).thenReturn(organizationId);
        when(entityManager.getReference(Organization.class, organizationId)).thenReturn(new Organization());
        when(passwordEncoder.encode(any())).thenReturn("h");
        when(roleRepository.findByCode("ROLE_DISPATCHER")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> userService.createUser(new EmployeeCreateRequestDto(
                "B", "b@test.com", null, "ROLE_DISPATCHER", "x")))
                .isInstanceOf(RoleNotFoundException.class);
    }

    @Test
    void loginSuccessAndFailures() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("a@test.com");
        user.setName("A");
        user.setStatus(UserStatusEnum.ACTIVE);
        user.setPasswordHash("hash");
        when(userRepository.findByEmailWithRoles("a@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("ok", "hash")).thenReturn(true);
        assertThat(userService.loginUser("a@test.com", "ok")).isSameAs(user);

        when(passwordEncoder.matches("bad", "hash")).thenReturn(false);
        assertThatThrownBy(() -> userService.loginUser("a@test.com", "bad"))
                .isInstanceOf(InvalidPasswordException.class);

        user.setStatus(UserStatusEnum.BLOCKED);
        assertThatThrownBy(() -> userService.loginUser("a@test.com", "ok"))
                .isInstanceOf(AccountUnavailableException.class);

        when(userRepository.findByEmailWithRoles("x@test.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> userService.loginUser("x@test.com", "ok"))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void updateChangePasswordAdminAndDelete() {
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setId(id);
        user.setEmail("old@test.com");
        user.setName("Old");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("new@test.com")).thenReturn(false);

        userService.updateUser(id, new EmployeeUpdateRequestDto("New", "new@test.com", null, null, null));
        assertThat(user.getName()).isEqualTo("New");
        assertThat(user.getEmail()).isEqualTo("new@test.com");

        when(passwordEncoder.encode("npass")).thenReturn("nhash");
        userService.changePassword(id, "npass");
        assertThat(user.getPasswordHash()).isEqualTo("nhash");

        Role role = new Role();
        role.setCode("ROLE_ADMIN");
        when(roleRepository.findAllByCodeIn(anyList())).thenReturn(List.of(role));
        userService.adminUpdateUser(id, new EmployeeAdminUpdateRequestDto(List.of("ADMIN"), "ACTIVE"));
        assertThat(user.getStatus()).isEqualTo(UserStatusEnum.ACTIVE);

        when(userRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(user));
        userService.deleteById(id);
        assertThat(user.getStatus()).isEqualTo(UserStatusEnum.BUSY);
        verify(userRepository).delete(user);
    }

    @Test
    void getAllEmployeesWithEmptyAndStats() {
        UUID organizationId = UUID.randomUUID();
        when(organizationContext.getCurrentOrganizationId()).thenReturn(organizationId);
        when(userRepository.findAllWithRoles()).thenReturn(List.of());
        assertThat(userService.getAllEmployee()).isEmpty();

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Tech");
        user.setStatus(UserStatusEnum.ACTIVE);
        user.setRoles(Set.of());
        when(userRepository.findAllWithRoles()).thenReturn(List.of(user));
        when(orderRepository.getEmployeesStatsBatch(anyList(), eq(organizationId))).thenReturn(List.of());
        assertThat(userService.getAllEmployee()).hasSize(1);
    }

    @Test
    void findLeastLoadedEmployee() {
        User u1 = new User();
        u1.setId(UUID.randomUUID());
        User u2 = new User();
        u2.setId(UUID.randomUUID());
        when(userRepository.findByRoles_CodeAndStatus("ROLE_PLASTERER", UserStatusEnum.ACTIVE))
                .thenReturn(List.of(u1, u2));

        EmployeeLoadView load1 = new EmployeeLoadView() {
            public UUID getEmployeeId() { return u1.getId(); }
            public Long getTaskCount() { return 5L; }
        };
        EmployeeLoadView load2 = new EmployeeLoadView() {
            public UUID getEmployeeId() { return u2.getId(); }
            public Long getTaskCount() { return 1L; }
        };
        when(orderTaskRepository.getLoadForEmployees(anyList()))
                .thenReturn(List.of(load1, load2));

        assertThat(taskAssignmentService.findLeastLoadedEmployee("ROLE_PLASTERER")).isSameAs(u2);
    }

    @Test
    void findLeastLoadedNoEmployeesThrows() {
        when(userRepository.findByRoles_CodeAndStatus(eq("ROLE_X"), eq(UserStatusEnum.ACTIVE)))
                .thenReturn(List.of());
        assertThatThrownBy(() -> taskAssignmentService.findLeastLoadedEmployee("ROLE_X"))
                .isInstanceOf(NoAvailableEmployeeException.class);
    }

    @Test
    void findLeastLoadedSingleEmployee() {
        User only = new User();
        only.setId(UUID.randomUUID());
        when(userRepository.findByRoles_CodeAndStatus("ROLE_ADMIN", UserStatusEnum.ACTIVE))
                .thenReturn(List.of(only));
        assertThat(taskAssignmentService.findLeastLoadedEmployee("ROLE_ADMIN")).isSameAs(only);
    }
}
