# API: быстрый справочник

## Базовые правила

- Base URL локально: `http://localhost:8081/api/v1`
- Формат: JSON, кроме загрузки файлов
- Идентификаторы: UUID в строковом формате
- Даты: ISO-8601
- Авторизация: `Authorization: Bearer <JWT>`
- Полный актуальный контракт: `/api/v1/swagger-ui.html`

Swagger является главным источником полного списка endpoints и DTO. Этот документ содержит только
типовые сценарии интеграции.

## Вход

```bash
curl -X POST http://localhost:8081/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"operator@teethtech.kz","password":"Test1234!"}'
```

Для последующих запросов передайте полученный access token:

```bash
curl http://localhost:8081/api/v1/tasks/kanban/my \
  -H 'Authorization: Bearer YOUR_ACCESS_TOKEN'
```

## Основные группы endpoints

| Путь | Назначение |
|---|---|
| `/auth` | Вход, refresh и завершение сессий |
| `/users`, `/roles` | Сотрудники и роли |
| `/clinics` | Клиники, врачи, пациенты и заказы клиники |
| `/orders` | Создание и управление заказами |
| `/tasks` | Задачи, статусы, назначения, история и файлы |
| `/workflow`, `/order-statuses` | Workflow и статусы |
| `/work-types`, `/materials`, `/colors` | Справочники производства |
| `/stock`, `/inventory-checks`, `/procurement` | Склад и закупки |
| `/finance` | Финансовые операции и отчёты |
| `/notifications` | Уведомления |
| `/analytics` | Аналитика |
| `/incoming-requests` | Обработка внешних заявок |
| `/admin` | Административные настройки и аудит |

## Предварительное назначение

Сначала получите серверный список статусов и допустимых сотрудников:

```bash
curl http://localhost:8081/api/v1/tasks/work-types/WORK_TYPE_UUID/assignable-statuses \
  -H 'Authorization: Bearer YOUR_ACCESS_TOKEN'
```

Фрагмент ответа имеет вид:

```json
[
  {
    "statusId": "STATUS_UUID",
    "statusCode": "MODELING",
    "statusName": "Моделирование",
    "requiredRole": "ROLE_OPERATOR",
    "sortOrder": 4,
    "eligibleAssignees": [
      {
        "userId": "USER_UUID",
        "fullName": "Олег CAD/CAM оператор",
        "activeTaskCount": 1,
        "isCurrent": false
      }
    ]
  }
]
```

При создании или обновлении задачи отправляйте UUID из одного и того же элемента ответа:

```json
{
  "assignmentMode": "PREASSIGNED",
  "statusAssignees": [
    {
      "statusId": "MODELING_STATUS_UUID",
      "userId": "OPERATOR_USER_UUID"
    },
    {
      "statusId": "CERAMICS_STATUS_UUID",
      "userId": "CERAMIST_USER_UUID"
    }
  ]
}
```

План должен включать все статусы, возвращённые `assignable-statuses`. Backend отклоняет пропуски,
лишние статусы, дубликаты, неизвестного пользователя и несоответствие роли.

## Ошибки

Типовые HTTP-коды:

| Код | Значение |
|---|---|
| `400` | Некорректный запрос или ошибка валидации |
| `401` | JWT отсутствует, истёк или невалиден |
| `403` | Недостаточно прав |
| `404` | Сущность не найдена |
| `409` | Конфликт с текущим состоянием данных |
| `500` | Непредвиденная ошибка backend |

Frontend должен показывать серверное сообщение пользователю и логировать status code, URL и response
body для диагностики. JWT и пароли в лог писать нельзя.
