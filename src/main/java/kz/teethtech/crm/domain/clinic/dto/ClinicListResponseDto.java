package kz.teethtech.crm.domain.clinic.dto;

import java.util.UUID;

public record ClinicListResponseDto(
        UUID id,                 // ID для фронтенда (чтобы работали ссылки)
//        Long displayId,          // Порядковый номер (как "1" на скриншоте), если используешь Long id
        String name,             // "Клиника 1"
        String address,          // "Адрес 1"
        String phone,            // "+7 777 000 00 00"
        Long totalOrders,        // Кол-во заказов (10)
        Long activeOrders,       // Активные заказы (2)
        Long completedOrders     // Завершенные заказы (8)
) {}