# Гибкие правила зарплаты

## Назначение

`V27` добавляет зарплатный план сотрудника, правила оплаты завершённых этапов,
неизменяемые начисления и месячный лимит выплаты с переносом.

Старые endpoints `/salaries/config` и `/salaries/statements` сохранены для
обратной совместимости. Новый UI должен использовать `/salaries/plans` и
`/salaries/calculations`.

Базовый API prefix приложения: `/api/v1`.

## Режимы правила

- `INCLUDED_IN_BASE` — факт работы сохраняется, отдельное начисление равно нулю;
- `PAID_EXTRA` — сумма входит в дополнительную часть зарплаты;
- `NOT_PAYABLE` — этап сохраняется только для статистики;
- `REQUIRES_REVIEW` — сумма рассчитана, но не входит в ведомость до появления
  отдельного процесса подтверждения.

Методы расчёта:

- `ONCE_PER_STAGE`;
- `TASK_QUANTITY`;
- `TEETH_COUNT`;
- `PERCENT_OF_TASK`.

Наиболее конкретное правило побеждает: `этап + вид работы`, затем `этап`,
затем `вид работы`, затем общее. При одинаковой специфичности используется
наибольший `priority`.

Обратный переход workflow не создаёт положительное начисление.

## REST API

### Сохранить план

`PUT /salaries/plans/{userId}`

```json
{
  "userId": "UUID",
  "name": "Сканировщик: оклад + дополнительные работы",
  "baseSalary": 300000,
  "monthlyCap": 500000,
  "capMode": "TOTAL",
  "carryForward": true,
  "effectiveFrom": "2026-08-01",
  "effectiveTo": null,
  "active": true
}
```

`capMode`: `TOTAL` или `VARIABLE_ONLY`.

### Получить план и правила

`GET /salaries/plans/{userId}`

### Добавить правило

`POST /salaries/plans/{planId}/rules`

Основная работа, включённая в оклад:

```json
{
  "name": "Сканирование включено в оклад",
  "workTypeId": null,
  "statusId": "UUID_ЭТАПА_СКАНИРОВАНИЕ",
  "treatment": "INCLUDED_IN_BASE",
  "calculationType": "TASK_QUANTITY",
  "rate": 0,
  "priority": 100,
  "effectiveFrom": "2026-08-01",
  "effectiveTo": null,
  "active": true
}
```

Дополнительная работа:

```json
{
  "name": "Моделирование оплачивается дополнительно",
  "workTypeId": null,
  "statusId": "UUID_ЭТАПА_МОДЕЛИРОВАНИЕ",
  "treatment": "PAID_EXTRA",
  "calculationType": "TASK_QUANTITY",
  "rate": 3000,
  "priority": 100,
  "effectiveFrom": "2026-08-01",
  "effectiveTo": null,
  "active": true
}
```

Изменение и удаление:

- `PUT /salaries/rules/{ruleId}`;
- `DELETE /salaries/rules/{ruleId}`.

Удаление является мягким: исторические начисления сохраняются.

### Предварительный расчёт

`GET /salaries/calculations/preview?employeeId={UUID}&start={ISO_OFFSET}&end={ISO_OFFSET}`

Ответ содержит:

- `baseSalary`;
- `extraAccrued`;
- `grossAccrued`;
- `carryIn`;
- `available`;
- `monthlyCap`;
- `payable`;
- `carryOut`;
- `accruals`.

### Сформировать ведомость

`POST /salaries/calculations/statements`

```json
{
  "employeeId": "UUID",
  "start": "2026-08-01T00:00:00+05:00",
  "end": "2026-08-31T23:59:59+05:00",
  "comment": "Зарплата за август"
}
```

Создание запрещено, если у сотрудника уже есть ведомость с пересекающимся
периодом. Начисления привязываются к ведомости и второй раз в неё не попадут.
Входящий перенос берётся только из последней оплаченной ведомости.

## Автоматическое начисление

Когда сотрудник переводит задачу на следующий этап, backend считает завершённым
предыдущий этап и фиксирует исполнителя, правило, количество, ставку и сумму.
Последующее изменение правила не меняет существующее начисление.

