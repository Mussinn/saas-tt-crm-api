# Prompt для frontend: создание WorkType с промежуточными этапами

Обнови форму и API-интеграцию создания вида работы с workflow.

## Новый контракт

Endpoint:

```http
POST /api/v1/admin/workflow/work-types
```

Frontend отправляет в `stages` **только промежуточные производственные этапы**.
Не добавляй и не отправляй системные статусы:

- `TODO`;
- `WAITING_FOR_APPROVAL`;
- `ORDER_CLOSED`.

Backend всегда автоматически строит полную цепочку:

```text
TODO → <первый промежуточный этап> → ... → <последний промежуточный этап>
→ WAITING_FOR_APPROVAL → ORDER_CLOSED
```

## Request

```json
{
  "workTypeCode": "ZIRCON_CROWN",
  "workTypeName": "Циркониевая коронка",
  "description": "Изготовление циркониевой коронки",
  "stages": [
    {
      "code": "MODELING",
      "name": "Моделирование",
      "description": "CAD-моделирование конструкции",
      "colorHex": "#22C55E",
      "requiredRole": "ROLE_MODELER",
      "materialReportRequired": false,
      "allowUnplannedMaterials": false
    },
    {
      "code": "MILLING",
      "name": "Фрезеровка",
      "description": "Фрезеровка конструкции",
      "colorHex": "#0891B2",
      "requiredRole": "ROLE_OPERATOR",
      "materialReportRequired": true,
      "allowUnplannedMaterials": false
    }
  ]
}
```

Поля `initial`, `terminal` и `review` удалены из элементов `stages` и отправляться
не должны. В `stages` должен быть минимум один элемент.

`requiredRole` — роль сотрудника промежуточного этапа. Значения
`materialReportRequired` и `allowUnplannedMaterials` применяются при завершении
этого этапа и переходе к следующему.

## Изменения интерфейса

1. Покажи `TODO` в начале конструктора как заблокированный системный этап.
2. Покажи `WAITING_FOR_APPROVAL` и `ORDER_CLOSED` в конце как заблокированные
   системные этапы.
3. Пользователь может добавлять, редактировать, удалять и менять порядок только
   промежуточных этапов.
4. Для системных этапов не показывай кнопки удаления, редактирования и
   перетаскивания.
5. Не включай системные этапы в массив `stages` при отправке формы.
6. Запрети коды `TODO`, `WAITING_FOR_APPROVAL`, `ORDER_CLOSED` без учёта регистра.
7. Перед отправкой проверь:
   - заполнены `workTypeCode` и `workTypeName`;
   - есть минимум один промежуточный этап;
   - у каждого этапа заполнены `code`, `name`, `requiredRole`;
   - коды промежуточных этапов не повторяются.
8. После успешного ответа используй возвращённый `steps`: ответ содержит уже
   полную цепочку вместе с автоматически добавленными системными переходами.

Переход `WAITING_FOR_APPROVAL → ORDER_CLOSED` backend создаёт с ролью
`ROLE_DISPATCHER`. Frontend не должен запрашивать эту роль в форме.

## Обработка ошибок

Показывай серверное сообщение пользователю. В частности backend может вернуть:

- системный код был передан как промежуточный;
- роль отсутствует в базе;
- код WorkType уже существует;
- обязательный системный статус некорректно настроен или отсутствует.

