package kz.teethtech.crm.domain.identity.service;

import kz.teethtech.crm.domain.identity.dto.DynamicRoleCreateRequest;
import kz.teethtech.crm.domain.identity.dto.DynamicRoleUpdateRequest;
import kz.teethtech.crm.domain.identity.dto.RoleResponseDto;
import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.exception.RoleBusinessException;
import kz.teethtech.crm.domain.identity.exception.RoleNotFoundException;
import kz.teethtech.crm.domain.identity.repository.RoleRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository roles;
    private final WorkflowStepRepository workflowSteps;

    @Transactional(readOnly = true)
    public List<RoleResponseDto> getAll() {
        return roles.findAllByOrderBySystemManagedDescCodeAsc().stream().map(this::toDto).toList();
    }

    @Transactional
    public RoleResponseDto createDynamic(DynamicRoleCreateRequest request) {
        String code = normalizeCode(request.code());
        if (roles.existsByCode(code)) {
            throw new RoleBusinessException("Роль с кодом " + code + " уже существует");
        }
        Role role = new Role();
        role.setCode(code);
        role.setDescription(request.name().trim());
        role.setSystemManaged(false);
        return toDto(roles.save(role));
    }

    @Transactional
    public RoleResponseDto updateDynamic(UUID id, DynamicRoleUpdateRequest request) {
        Role role = find(id);
        assertDynamic(role);
        role.setDescription(request.name().trim());
        return toDto(role);
    }

    @Transactional
    public void deleteDynamic(UUID id) {
        Role role = find(id);
        assertDynamic(role);
        long userCount = roles.countAssignedUsers(id);
        long workflowCount = workflowSteps.countByRequiredRole(role.getCode());
        if (userCount > 0 || workflowCount > 0) {
            throw new RoleBusinessException(
                    "Нельзя удалить используемую роль: сотрудников — " + userCount
                            + ", переходов workflow — " + workflowCount);
        }
        roles.delete(role);
    }

    public String requireExistingCode(String rawCode) {
        String code = normalizeCode(rawCode);
        if (roles.findByCode(code).isEmpty()) {
            throw new RoleNotFoundException(code);
        }
        return code;
    }

    private Role find(UUID id) {
        return roles.findById(id).orElseThrow(() -> new RoleNotFoundException(id.toString()));
    }

    private void assertDynamic(Role role) {
        if (role.isSystemManaged()) {
            throw new RoleBusinessException("Системную роль нельзя изменять или удалять");
        }
    }

    private RoleResponseDto toDto(Role role) {
        long assignedUsers = role.getId() == null ? 0 : roles.countAssignedUsers(role.getId());
        long steps = role.getId() == null ? 0 : workflowSteps.countByRequiredRole(role.getCode());
        return new RoleResponseDto(role.getId(), role.getCode(), role.getDescription(),
                role.isSystemManaged(), assignedUsers, steps,
                !role.isSystemManaged() && assignedUsers == 0 && steps == 0);
    }

    private String normalizeCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new RoleBusinessException("Код роли обязателен");
        }
        String value = rawCode.trim().toUpperCase(Locale.ROOT);
        if (value.startsWith("ROLE_")) {
            value = value.substring(5);
        }
        value = value.replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
        if (value.isBlank()) {
            throw new RoleBusinessException("Код роли должен содержать латинские буквы или цифры");
        }
        String result = "ROLE_" + value;
        if (result.length() > 50) {
            throw new RoleBusinessException("Код роли не должен превышать 50 символов");
        }
        return result;
    }
}
