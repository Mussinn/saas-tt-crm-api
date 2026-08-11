package kz.teethtech.crm.shared.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // --- ОБЩИЕ ---
    INTERNAL_SERVER_ERROR("SYS_001", "Внутренняя ошибка сервера"),
    VALIDATION_FAILED("VAL_001", "Ошибка валидации данных"),

    // --- Справочники (DIC - Dictionary) ---
    ROLE_NOT_FOUND("DIC_001", "Роль не найдена"),
    WORK_TYPE_NOT_FOUND("DIC_002", "Вид работы не найден"),
    MATERIAL_NOT_FOUND("DIC_003", "Материал не найден"),
    COLOR_NOT_FOUND("DIC_004", "Цвет не найден"),
    ORDER_STATUS_NOT_FOUND("DIC_005", "Статус заказа не найден"),

    // --- Доменные сущности (ENT - Entity) ---
    USER_NOT_FOUND("ENT_001", "Сотрудник не найден"),
    CLINIC_NOT_FOUND("ENT_002", "Клиника не найдена"),
    PATIENT_CARD_NOT_FOUND("ENT_003", "Карточка пациента не найдена"),
    DOCTOR_CARD_NOT_FOUND("ENT_004", "Карточка врача не найдена"),
    ORDER_NOT_FOUND("ENT_005", "Наряд не найден"),
    ORDER_TASK_NOT_FOUND("ENT_006", "Техническая задача не найдена"),

    // --- Бизнес-правила (BUS - Business Logic) ---
    ORDER_ALREADY_CLOSED("BUS_001", "Наряд уже закрыт и не подлежит изменению"),
    INVALID_STATUS_TRANSITION("BUS_002", "Недопустимый переход статуса"),
    TOOTH_NUMBER_INVALID("BUS_003", "Некорректный номер зуба"),
    NO_AVAILABLE_EMPLOYEE("BUS_004", "Нет доступных специалистов с данной ролью"),
    DUPLICATE_RESOURCE("BUS_005", "Ресурс с таким кодом уже существует");

    private final String code;
    private final String message;
}