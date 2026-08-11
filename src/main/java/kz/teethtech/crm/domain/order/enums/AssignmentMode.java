package kz.teethtech.crm.domain.order.enums;

public enum AssignmentMode {
    /**
     * Назначить наименее загруженного сотрудника с нужной ролью при переходе статуса.
     */
    AUTO,

    /**
     * Использовать заранее выбранных ответственных по каждому промежуточному статусу.
     */
    PREASSIGNED
}
