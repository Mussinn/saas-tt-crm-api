package kz.teethtech.crm.domain.finance.service;

import kz.teethtech.crm.domain.finance.exception.SalaryConfigNotFoundException;
import kz.teethtech.crm.domain.finance.repository.*;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SalaryServiceTest {
    @Mock SalaryConfigRepository salaryConfigRepository;
    @Mock SalaryStatementRepository salaryStatementRepository;
    @Mock OrderTaskRepository orderTaskRepository;
    @Mock UserRepository userRepository;
    @Mock SalaryPaymentTypeRuleRepository paymentTypeRuleRepository;
    @Mock SalaryStatementStatusRuleRepository statementStatusRuleRepository;
    @InjectMocks SalaryService service;

    @Test
    void missingConfigIsReportedAsNotFound() {
        UUID userId = UUID.randomUUID();
        when(salaryConfigRepository.findByUserIdWithUser(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getConfigByUserId(userId))
                .isInstanceOf(SalaryConfigNotFoundException.class)
                .hasMessageContaining(userId.toString());
    }
}
