package kz.teethtech.crm.domain.finance.service;

import kz.teethtech.crm.domain.finance.dto.SalaryPaymentTypeRuleDto;
import kz.teethtech.crm.domain.finance.dto.SalaryStatementStatusRuleDto;
import kz.teethtech.crm.domain.finance.entity.SalaryPaymentTypeRule;
import kz.teethtech.crm.domain.finance.entity.SalaryStatementStatusRule;
import kz.teethtech.crm.domain.finance.repository.SalaryPaymentTypeRuleRepository;
import kz.teethtech.crm.domain.finance.repository.SalaryStatementStatusRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class FinanceRuleService {
    private final SalaryPaymentTypeRuleRepository paymentTypeRepository;
    private final SalaryStatementStatusRuleRepository statusRepository;

    @Transactional(readOnly = true)
    public List<SalaryPaymentTypeRuleDto> getPaymentTypes() {
        return paymentTypeRepository.findAllByOrderByCodeAsc().stream().map(this::toDto).toList();
    }

    @Transactional
    public SalaryPaymentTypeRuleDto savePaymentType(SalaryPaymentTypeRuleDto dto) {
        String code = normalize(dto.code());
        SalaryPaymentTypeRule rule = paymentTypeRepository.findById(code).orElseGet(SalaryPaymentTypeRule::new);
        rule.setCode(code);
        rule.setName(dto.name().trim());
        rule.setDescription(dto.description());
        rule.setIncludesBaseSalary(dto.includesBaseSalary());
        rule.setIncludesPiecework(dto.includesPiecework());
        rule.setActive(dto.active());
        if (!rule.isIncludesBaseSalary() && !rule.isIncludesPiecework()) {
            throw new IllegalArgumentException("Тип оплаты должен включать оклад, сдельную часть или оба компонента");
        }
        return toDto(paymentTypeRepository.save(rule));
    }

    @Transactional(readOnly = true)
    public List<SalaryStatementStatusRuleDto> getStatementStatuses() {
        return statusRepository.findAllByOrderByCodeAsc().stream().map(this::toDto).toList();
    }

    @Transactional
    public SalaryStatementStatusRuleDto saveStatementStatus(SalaryStatementStatusRuleDto dto) {
        String code = normalize(dto.code());
        SalaryStatementStatusRule rule = statusRepository.findById(code).orElseGet(SalaryStatementStatusRule::new);

        if ((dto.initial() || dto.marksPaid()) && !dto.active()) {
            throw new IllegalArgumentException("Начальный и платёжный статусы должны быть активными");
        }

        if (dto.initial()) {
            statusRepository.findByInitialTrue()
                    .filter(current -> !current.getCode().equals(code))
                    .ifPresent(current -> current.setInitial(false));
        }
        if (dto.marksPaid()) {
            statusRepository.findByMarksPaidTrue()
                    .filter(current -> !current.getCode().equals(code))
                    .ifPresent(current -> current.setMarksPaid(false));
        }
        statusRepository.flush();

        rule.setCode(code);
        rule.setName(dto.name().trim());
        rule.setDescription(dto.description());
        rule.setInitial(dto.initial());
        rule.setMarksPaid(dto.marksPaid());
        rule.setTerminal(dto.terminal());
        rule.setDeletable(dto.deletable());
        rule.setActive(dto.active());

        if (rule.isInitial() && rule.isTerminal()) {
            throw new IllegalArgumentException("Начальный статус ведомости не может быть терминальным");
        }
        return toDto(statusRepository.save(rule));
    }

    private SalaryPaymentTypeRuleDto toDto(SalaryPaymentTypeRule rule) {
        return new SalaryPaymentTypeRuleDto(rule.getCode(), rule.getName(), rule.getDescription(),
                rule.isIncludesBaseSalary(), rule.isIncludesPiecework(), rule.isActive());
    }

    private SalaryStatementStatusRuleDto toDto(SalaryStatementStatusRule rule) {
        return new SalaryStatementStatusRuleDto(rule.getCode(), rule.getName(), rule.getDescription(),
                rule.isInitial(), rule.isMarksPaid(), rule.isTerminal(), rule.isDeletable(), rule.isActive());
    }

    private String normalize(String value) {
        return value.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
    }
}
