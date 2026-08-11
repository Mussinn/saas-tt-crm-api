package kz.teethtech.crm.domain.order.dto;

import java.util.List;

public record EmployeeKanbanBoardDto(
        KanbanColumnDto previousColumn, // Слева: входящие / предыдущий этап
        KanbanColumnDto currentColumn,  // В центре: текущие задачи сотрудника
        KanbanColumnDto nextColumn      // Справа: отправленные далее / следующий этап
) {}