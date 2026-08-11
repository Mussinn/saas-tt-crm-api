# Prompt для обновления frontend: несколько материалов в OrderTask

Скопируйте текст ниже в задачу frontend-разработчику или AI-агенту.

---

Обнови frontend TeethTech CRM под новый breaking API производственных задач. Не добавляй fallback на старые
поля: backend больше не принимает `materialId` и не возвращает `materialName` в карточке задачи.

## 1. Создание заказа и отдельной задачи

Во всех request-моделях задачи замени:

```ts
materialId: string
```

на:

```ts
materialIds: string[]
```

`materialIds` обязателен, должен содержать минимум один уникальный UUID. Используй multi-select справочника
материалов. Запрещай отправку пустого массива и удаляй дубликаты до запроса.

Пример задачи при создании заказа:

```json
{
  "workTypeId": "uuid",
  "quantity": 2,
  "toothNumbers": [11, 12],
  "colorId": "uuid",
  "materialIds": ["zirconia-uuid", "ceramic-uuid", "glaze-uuid"],
  "pricePerUnit": 25000,
  "discountPercent": 0,
  "assignmentMode": "AUTO",
  "statusAssignees": []
}
```

Для update задачи поле `materialIds` необязательно. Если пользователь изменяет набор, отправляй весь новый
массив, а не только добавленные/удалённые элементы. После начала материальных деклараций backend запретит
изменять материалы, вид работы или количество — покажи текст бизнес-ошибки пользователю.

## 2. Карточки Kanban и dashboard

В `OrderTaskDto` и dashboard card замени:

```ts
materialName: string
```

на:

```ts
materialIds: string[];
materialNames: string[];
```

Отображай `materialNames` как chips/tags. В компактной карточке показывай первые два значения и
`+N`, при раскрытии — полный список. Поиск на клиенте должен искать по каждому имени.

## 3. План и факт склада

Справочные `materialIds` задачи и складские `nomenclatureId` — разные сущности. Не подставляй material UUID
в отчёт расхода. После выбора нескольких материалов backend объединяет их рецепты и возвращает фактический
список складских компонентов:

```http
GET /tasks/{taskId}/material-plan
GET /tasks/{taskId}/material-accounting
GET /tasks/{taskId}/material-usages
```

Форму расхода строй по `nomenclatureId` из `material-plan`. Разрешай добавление другой номенклатуры только если
у текущего workflow-перехода `allowUnplannedMaterials=true`.

При смене статуса отправляй существующий контракт:

```json
{
  "nextStatusId": "uuid",
  "materialReportId": "стабильный UUID одной попытки",
  "materialUsages": [
    {
      "nomenclatureId": "uuid",
      "issuedQuantity": 10,
      "consumedQuantity": 8,
      "wasteQuantity": 1,
      "returnedQuantity": 1,
      "note": "Комментарий"
    }
  ]
}
```

Валидируй `issued = consumed + waste + returned`. Сохраняй один `materialReportId` при retry запроса.

## 4. Экран бухгалтерского план/факт

По `GET /tasks/{taskId}/material-accounting` покажи таблицу:

```text
Материал склада | План-норма | План-потери | План-всего | Выдано |
Факт | Факт-потери | Возврат | Списание | Отклонение | Себестоимость
```

Пока `finalized=false`, подпиши данные как предварительные, а себестоимость не считай на frontend. После
`finalized=true` используй только `finalizedCost`, возвращённый backend. Положительное `varianceQuantity`
подсвечивай как перерасход, отрицательное — как экономию.

## 5. Завершение

При переходе задачи в терминальный статус предупреди пользователя, что накопленный материальный факт будет
окончательно списан и заблокирован от редактирования. Заказ считается закрытым только после завершения и
материальной финализации всех задач.

## 6. Проверки frontend

- создание задачи с 1, 2 и 5 материалами;
- запрет пустого `materialIds`;
- отсутствие дубликатов;
- update перед первой декларацией;
- вывод нескольких chips в Kanban/dashboard;
- построение расхода по номенклатуре, а не по справочному Material;
- retry перехода с тем же `materialReportId`;
- план/факт до и после terminal-перехода;
- корректный вывод backend-ошибки при попытке изменить финализированную задачу.

## 7. Breaking changes закупки и запасов

Удали экран/справочник и запрос `GET /warehouses`. Сущности склада-локации больше нет. Удали `warehouseId`
из формы, request и response закупки.

Создание закупки теперь отправляется как:

```json
{
  "supplierId": "uuid",
  "expectedAt": "2026-08-10T10:00:00+05:00",
  "items": [{"nomenclatureId": "uuid", "quantity": 10, "unitPrice": 1200}]
}
```

При каждой новой приёмке создай стабильный UUID `receiptId` и сохраняй его при retry:

```json
{
  "receiptId": "uuid",
  "items": [{"itemId": "uuid", "quantity": 5, "lotNumber": "LOT-1", "expiresAt": "2028-01-01"}]
}
```

Ответ закупки больше не содержит `warehouseId`, но содержит `receivedAmount`; каждая строка также содержит
`receivedAmount`. Не рассчитывай повторный приход на frontend. При сетевой ошибке повторяй тот же `receiptId`.

---
