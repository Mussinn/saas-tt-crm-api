package kz.teethtech.crm.domain.identity.service;

import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.enums.UserStatusEnum;
import kz.teethtech.crm.domain.identity.exception.NoAvailableEmployeeException;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.order.dto.EmployeeLoadView;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskAssignmentService {

    private final UserRepository userRepository;
    private final OrderTaskRepository orderTaskRepository;

    @Transactional(readOnly = true)
    public User findLeastLoadedEmployee(String roleCode) {
        List<User> employees = userRepository.findByRoles_CodeAndStatus(roleCode, UserStatusEnum.ACTIVE);

        if (employees.isEmpty()) {
            throw new NoAvailableEmployeeException(roleCode);
        }

        if (employees.size() == 1) {
            return employees.get(0);
        }

        List<UUID> employeeIds = employees.stream().map(User::getId).toList();
        Map<UUID, Long> loadMap = orderTaskRepository.getLoadForEmployees(employeeIds)
                .stream()
                .collect(Collectors.toMap(
                        EmployeeLoadView::getEmployeeId,
                        EmployeeLoadView::getTaskCount
                ));

        return employees.stream()
                .min(Comparator.comparingLong(emp -> loadMap.getOrDefault(emp.getId(), 0L)))
                .orElseThrow();
    }
}
