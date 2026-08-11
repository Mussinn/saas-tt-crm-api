package kz.teethtech.crm.domain.identity.service;

import kz.teethtech.crm.domain.identity.dto.DynamicRoleCreateRequest;
import kz.teethtech.crm.domain.identity.dto.DynamicRoleUpdateRequest;
import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.exception.RoleBusinessException;
import kz.teethtech.crm.domain.identity.repository.RoleRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RoleServiceTest {

    private final RoleRepository roles = mock(RoleRepository.class);
    private final WorkflowStepRepository workflowSteps = mock(WorkflowStepRepository.class);
    private final RoleService service = new RoleService(roles, workflowSteps);

    @Test
    void createsNormalizedDynamicRoleWithoutAcceptingSystemFlag() {
        when(roles.existsByCode("ROLE_METAL_PRINTER")).thenReturn(false);
        when(roles.save(any())).thenAnswer(invocation -> {
            Role role = invocation.getArgument(0);
            role.setId(UUID.randomUUID());
            return role;
        });

        var result = service.createDynamic(
                new DynamicRoleCreateRequest(" metal printer ", "Оператор печати металла"));

        assertThat(result.code()).isEqualTo("ROLE_METAL_PRINTER");
        assertThat(result.systemManaged()).isFalse();
        assertThat(result.deletable()).isTrue();
    }

    @Test
    void systemRoleCannotBeChangedOrDeleted() {
        UUID id = UUID.randomUUID();
        Role role = role(id, "ROLE_ADMIN", true);
        when(roles.findById(id)).thenReturn(Optional.of(role));

        assertThatThrownBy(() -> service.updateDynamic(id, new DynamicRoleUpdateRequest("Новый админ")))
                .isInstanceOf(RoleBusinessException.class);
        assertThatThrownBy(() -> service.deleteDynamic(id))
                .isInstanceOf(RoleBusinessException.class);
        verify(roles, never()).delete(any());
    }

    @Test
    void usedDynamicRoleCannotBeDeleted() {
        UUID id = UUID.randomUUID();
        Role role = role(id, "ROLE_METAL_PRINTER", false);
        when(roles.findById(id)).thenReturn(Optional.of(role));
        when(roles.countAssignedUsers(id)).thenReturn(2L);
        when(workflowSteps.countByRequiredRole(role.getCode())).thenReturn(3L);

        assertThatThrownBy(() -> service.deleteDynamic(id))
                .isInstanceOf(RoleBusinessException.class)
                .hasMessageContaining("сотрудников — 2")
                .hasMessageContaining("workflow — 3");
        verify(roles, never()).delete(any());
    }

    @Test
    void unusedDynamicRoleCanBeDeleted() {
        UUID id = UUID.randomUUID();
        Role role = role(id, "ROLE_METAL_PRINTER", false);
        when(roles.findById(id)).thenReturn(Optional.of(role));

        service.deleteDynamic(id);

        verify(roles).delete(role);
    }

    private Role role(UUID id, String code, boolean systemManaged) {
        Role role = new Role();
        role.setId(id);
        role.setCode(code);
        role.setDescription(code);
        role.setSystemManaged(systemManaged);
        return role;
    }
}
