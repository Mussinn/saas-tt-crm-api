# Модель данных (концептуальная)

Диаграмма показывает только ключевые поля и связи, отражённые в описании системы. Точные типы данных,
индексы и служебные технические поля (created_at, версии оптимистичной блокировки и т.п.) намеренно опущены
или показаны только там, где явно упомянуты в описании (например, `version` у `StockBalance`).

```mermaid
erDiagram
    User ||--o{ ClinicUserCard : "может быть привязан (доп.)"
    User }o--o{ Role : "имеет роли"
    Clinic ||--o{ ClinicUserCard : "содержит карточки"
    ClinicUserCard ||--o{ Order : "врач или пациент в"
    Clinic ||--o{ Order : "заказчик"
    Clinic ||--o{ Invoice : "получатель счёта"

    Order ||--o{ OrderTask : "состоит из"
    OrderTask }o--|| OrderStatus : "имеет статус"
    OrderTask ||--o{ WorkflowStep : "проходит переходы"
    OrderTask ||--o{ QualityIncident : "может иметь инцидент"
    OrderTask ||--o{ StockReserve : "резервирует материал"
    OrderTask }o--o| SalaryStatement : "включена в ведомость"
    OrderTask ||--o{ Attachment : "имеет вложения"

    IncomingRequest ||--o| Order : "порождает"

    Nomenclature ||--o| StockBalance : "имеет остаток"
    Nomenclature ||--o{ StockReserve : "резервируется"
    Nomenclature ||--o{ StockMovement : "движется"
    Nomenclature ||--o{ StockLot : "имеет партии"
    Nomenclature ||--o{ PurchaseOrderItem : "заказывается"
    Nomenclature ||--o{ InventoryCheckItem : "проверяется"

    Supplier ||--o{ PurchaseOrder : "поставляет по"
    PurchaseOrder ||--o{ PurchaseOrderItem : "содержит"
    PurchaseOrderItem ||--o{ StockLot : "порождает партию"

    InventoryCheck ||--o{ InventoryCheckItem : "содержит позиции"

    Order ||--o{ Invoice : "выставляется по"
    Invoice ||--o{ InvoicePayment : "оплачивается"
    FinancePeriod ||--o{ Invoice : "ограничивает по дате"
    FinancePeriod ||--o{ InvoicePayment : "ограничивает по дате"

    User ||--o| SalaryConfig : "имеет конфигурацию"
    User ||--o{ SalaryStatement : "получает ведомости"

    User ||--o{ Notification : "получает"
    Notification ||--o| OutboxEvent : "может порождать"

    User {
        uuid id
        string email
        string passwordHash
        boolean active
    }

    Role {
        uuid id
        string name
    }

    Clinic {
        uuid id
        string name
        string address
        string bin
        decimal discountPercent
        boolean deleted
    }

    ClinicUserCard {
        uuid id
        uuid clinicId
        string fullName
        string cardRole "doctor | patient"
    }

    Order {
        uuid id
        string number
        uuid clinicId
        uuid patientCardId
        uuid doctorCardId
        date deadline
        decimal totalAmount
        decimal paidAmount
        date completedAt
        boolean active
    }

    OrderTask {
        uuid id
        uuid orderId
        string status
        string workType
        string material
        string color
        string toothNumbers
        int quantity
        decimal unitPrice
        decimal discountPercent
        decimal totalAmount
        uuid assignedUserId
        string assignmentMode
    }

    OrderStatus {
        string code
        boolean initial
        boolean terminal
        boolean review
        boolean active
    }

    WorkflowStep {
        uuid id
        string workType
        string fromStatus
        string toStatus
        string requiredRole
        int order
        boolean active
    }

    QualityIncident {
        uuid id
        uuid taskId
        string type
        string status
        string reasonCode
        string description
        uuid responsibleUserId
        decimal materialDamage
        decimal salaryDeduction
    }

    Nomenclature {
        uuid id
        string code
        string name
        string unit
        decimal minBalance
        boolean active
    }

    StockBalance {
        uuid nomenclatureId
        decimal physicalQuantity
        int version
        datetime updatedAt
    }

    StockReserve {
        uuid id
        uuid orderId
        uuid taskId
        uuid nomenclatureId
        decimal reservedQuantity
    }

    StockMovement {
        uuid id
        uuid nomenclatureId
        string type
        decimal quantity
        string reason
        string referenceType
        uuid referenceId
        decimal balanceAfter
        datetime date
    }

    StockLot {
        uuid id
        uuid nomenclatureId
        uuid purchaseOrderItemId
        uuid receiptId
        string lotNumber
        date expiryDate
        decimal initialQuantity
        decimal remainingQuantity
        decimal unitCost
    }

    InventoryCheck {
        uuid id
        string status
        uuid authorId
        datetime startedAt
        datetime finishedAt
    }

    InventoryCheckItem {
        uuid id
        uuid inventoryCheckId
        uuid nomenclatureId
        decimal expectedQuantity
        decimal actualQuantity
        decimal discrepancy
    }

    Supplier {
        uuid id
        string name
        string bin
        boolean active
    }

    PurchaseOrder {
        uuid id
        string number
        uuid supplierId
        string status
        date expectedDate
        date receivedDate
        decimal totalAmount
    }

    PurchaseOrderItem {
        uuid id
        uuid purchaseOrderId
        uuid nomenclatureId
        decimal orderedQuantity
        decimal receivedQuantity
        decimal unitPrice
    }

    Invoice {
        uuid id
        string number
        uuid clinicId
        uuid orderId
        string status
        decimal amount
        decimal paidAmount
        date issuedAt
        date dueDate
    }

    InvoicePayment {
        uuid id
        uuid invoiceId
        decimal amount
        string method
        string externalReference
        date paidAt
        uuid authorId
        date reversedAt
        string reversalReason
    }

    FinancePeriod {
        uuid id
        date startDate
        date endDate
        string status
        uuid closedByUserId
        datetime closedAt
    }

    SalaryConfig {
        uuid id
        uuid userId
        string paymentType
        decimal baseSalary
        decimal commissionPercent
    }

    SalaryStatement {
        uuid id
        uuid userId
        string period
        string paymentType
        decimal baseAmount
        decimal pieceworkAmount
        decimal totalAmount
        int taskCount
        string status
        date paidAt
    }

    Attachment {
        uuid id
        uuid taskId
        string fileName
        string path
        string contentType
        long size
        string attachmentType
    }

    IncomingRequest {
        uuid id
        string status
        string externalId
        uuid apiKeyId
    }

    Notification {
        uuid id
        uuid userId
        string type
        string payload
        boolean read
    }

    OutboxEvent {
        uuid id
        string eventType
        string payload
        string status
        int attempts
        string lastError
    }
```

## Комментарии к модели

- Связи показаны концептуально; часть из них (например, `OrderTask` → `SalaryStatement`) — «многие к одному»,
  так как одна ведомость включает много задач.
- Учёт является единым для лаборатории: `StockBalance`, `StockLot`, закупки, резервы и инвентаризация ведутся
  по номенклатуре без фиктивного измерения `Warehouse`.
- Поля перечислены на уровне бизнес-модели; технические поля (аудит создания/изменения, мягкое удаление и
  т.п.) добавлены только там, где они явно упомянуты в исходном описании.
