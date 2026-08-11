package kz.teethtech.crm.domain.clinic.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ClinicDetailsResponseDto(
        UUID id,

        // Верхний аналитический блок (KPI плашки)
        Long totalOrdersCount,      // Всего заказов (1)
        BigDecimal totalAmount,     // Общая сумма нарядов (25 000 ₸)
        BigDecimal totalPaid,       // Оплачено (0 ₸)
        BigDecimal totalDebt,       // Долг клиники перед лабораторией (25 000 ₸)

        // Блок "Основные данные"
        String name,                // "Клиника 1"
        String phone,               // "+7 777 000 00 00"
        String address,             // "г. Астана, ул. Кабанбай батыра 10"
        String contactPerson,       // "Администратор Айжан"
        String email,               // "clinic@mail.com"
        String priceType,           // Тип прайса: "Индивидуальный прайс", "Общий"
        Integer discountPercent,    // Персональная скидка клиники (10%)
        String bin

        // Списки для нижних панелей
//        List<ClinicUserDto> doctors,
//        List<ClinicUserDto> patients,
//        List<ClinicOrderRowDto> orders
) {}