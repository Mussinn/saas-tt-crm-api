# Выставление счетов: контракт для frontend

Документ описывает рекомендуемый сценарий работы бухгалтерии. Base URL: `/api/v1`.
Все методы требуют JWT пользователя с ролью `ROLE_ADMIN` или `ROLE_FINANCIER`.

## Бизнес-модель

Один заказ может иметь несколько счетов: например, отдельный счёт на аванс и отдельный на остаток.
Сумма всех неотменённых счетов не может превышать `Order.totalAmount`.

```text
Стоимость заказа = 150 000
Первый счёт       =  50 000
Остаток           = 100 000
Второй счёт       ≤ 100 000
```

Отменённые счета не входят в `invoicedAmount`. Оплаты учитываются отдельно и формируют долг.

## 1. Очередь заказов к выставлению

```http
GET /finance/invoices/orders/pending-invoicing?page=0&size=30
```

Возвращает только заказы, у которых `remainingToInvoice > 0`. Каждый элемент уже содержит клинику,
пациента, суммы и ранее созданные счета, поэтому дополнительных запросов для заполнения таблицы не
требуется.

## 2. Сводка одного заказа

```http
GET /finance/invoices/orders/{orderId}/billing-summary
```

Пример ответа:

```json
{
  "orderId": "2c0f4f18-6ad7-4bdb-a0e1-dfc50b770dd8",
  "orderNumber": "ORD-AB12CD34",
  "clinicId": "95ca1d85-383f-46b3-a1ec-cead3f5a172e",
  "clinicName": "Dental Clinic",
  "patientName": "Иванов Иван",
  "orderTotalAmount": 150000,
  "invoicedAmount": 50000,
  "paidAmount": 30000,
  "remainingToInvoice": 100000,
  "outstandingAmount": 20000,
  "invoices": []
}
```

Значения:

| Поле | Расчёт |
|---|---|
| `orderTotalAmount` | Стоимость производственных работ заказа |
| `invoicedAmount` | Сумма всех неотменённых счетов |
| `paidAmount` | Сумма зарегистрированных действующих оплат |
| `remainingToInvoice` | `orderTotalAmount - invoicedAmount`, минимум 0 |
| `outstandingAmount` | `invoicedAmount - paidAmount`, минимум 0 |

Frontend должен подставлять `clinicId`, `orderId` и `remainingToInvoice` в форму автоматически.

## 3. Создание черновика счёта

```http
POST /finance/invoices
Content-Type: application/json
```

```json
{
  "clinicId": "95ca1d85-383f-46b3-a1ec-cead3f5a172e",
  "orderId": "2c0f4f18-6ad7-4bdb-a0e1-dfc50b770dd8",
  "amount": 100000,
  "dueAt": "2026-07-30T18:00:00+05:00",
  "comment": "Окончательный расчёт по заказу ORD-AB12CD34"
}
```

Backend под блокировкой повторно рассчитывает остаток. Запрос будет отклонён, если:

- клиника не совпадает с клиникой заказа;
- сумма больше актуального остатка;
- финансовый период закрыт;
- заказ или клиника не найдены.

Успешно созданный счёт имеет начальный статус `DRAFT`.

## 4. Выставление счёта

```http
PATCH /finance/invoices/{invoiceId}/issue
```

Выставить можно только счёт в начальном статусе. После операции он получает статус `ISSUED` и дату
`issuedAt`. Повторное выставление отклоняется.

## 5. Регистрация оплаты

```http
POST /finance/invoices/{invoiceId}/payments
Content-Type: application/json
```

```json
{
  "amount": 50000,
  "paymentMethod": "BANK_TRANSFER",
  "externalReference": "BANK-2026-000123",
  "paidAt": "2026-07-20T11:30:00+05:00"
}
```

Оплату можно регистрировать только для выставленного или частично оплаченного счёта. Переплата
запрещена. Поддерживаются активные способы оплаты из административного справочника.

## 6. Фильтрация счетов

```http
GET /finance/invoices?orderId={orderId}&page=0&size=30
GET /finance/invoices?clinicId={clinicId}&page=0&size=30
GET /finance/invoices?orderId={orderId}&clinicId={clinicId}&page=0&size=30
```

Оба фильтра необязательны.

## Рекомендованный интерфейс

```text
Клиника:             Dental Clinic
Заказ:               ORD-AB12CD34
Стоимость заказа:    150 000 ₸
Уже выставлено:       50 000 ₸
Оплачено:             30 000 ₸
Осталось выставить:  100 000 ₸
Текущий долг:         20 000 ₸

Сумма нового счёта: [100 000]
Оплатить до:         [30.07.2026]
Комментарий:         [________________]
```

После успешного создания или оплаты frontend должен повторно запросить `billing-summary`, а не
пересчитывать итоговое состояние только локально.
