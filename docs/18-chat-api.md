# Внутренний чат

## Подключение

- REST base URL: `/api/v1/chats`.
- SockJS/STOMP endpoint: `/api/v1/ws-crm`.
- В STOMP `CONNECT` передаётся native header `Authorization: Bearer <JWT>`.
- Клиент подписывается только на `/user/queue/chat`. Сервер сам рассылает события участникам диалога.

WebSocket включён по умолчанию. Для аварийного отключения используется `APP_WEBSOCKET_ENABLED=false`.

## REST API

| Метод | URL | Назначение |
|---|---|---|
| `POST` | `/chats/direct` | Открыть или создать личный чат, body: `{"userId":"uuid"}` |
| `POST` | `/chats/groups` | Создать группу, body: `{"title":"Склад","memberIds":["uuid"]}` |
| `GET` | `/chats` | Чаты пользователя, последнее сообщение и `unreadCount` |
| `PATCH` | `/chats/{id}` | Переименовать группу (OWNER/ADMIN) |
| `GET` | `/chats/{id}/members` | Список участников |
| `POST` | `/chats/{id}/members` | Добавить участников (OWNER/ADMIN) |
| `DELETE` | `/chats/{id}/members/{userId}` | Удалить участника (OWNER/ADMIN) |
| `GET` | `/chats/{id}/messages?before=&size=50` | История сообщений, максимум 100 строк |
| `POST` | `/chats/{id}/messages` | Текст, body: `{"text":"...","replyToId":null}` |
| `POST` | `/chats/{id}/messages/file` | `multipart/form-data`: `file`, опционально `text`, `replyToId` |
| `GET` | `/chats/{id}/attachments/{attachmentId}/url` | Временная MinIO-ссылка |
| `POST` | `/chats/{id}/read` | Отметить диалог прочитанным |

Для отправки текста через STOMP клиент публикует `SendMessageRequest` в
`/app/chats/{conversationId}/messages`. Для отметки прочтения — в
`/app/chats/{conversationId}/read`.

## События

Подписка `/user/queue/chat` получает единый `ChatEvent`:

```json
{
  "type": "MESSAGE_CREATED",
  "conversationId": "uuid",
  "message": {
    "id": "uuid",
    "conversationId": "uuid",
    "senderId": "uuid",
    "senderName": "Айжан",
    "text": "Готово",
    "replyToId": null,
    "createdAt": "2026-07-18T22:00:00+05:00",
    "editedAt": null,
    "deleted": false,
    "attachments": []
  },
  "userId": null,
  "occurredAt": "2026-07-18T22:00:00+05:00"
}
```

Другие типы: `MESSAGES_READ` и `CHAT_UPDATED`.

## Пагинация и производительность

История использует keyset cursor `before`, а не дорогой offset. Значение `nextBefore` из ответа
передаётся в следующий запрос. Страница загружается фиксированными запросами: ID сообщений,
данные сообщений с отправителями и все вложения страницы одним batch. Ленивые коллекции в цикле
не обходятся, поэтому N+1 отсутствует.

Список диалогов строится одним PostgreSQL-запросом с последним сообщением, именем собеседника и
счётчиком непрочитанных. Индексы покрывают участника и ленту `(conversation_id, created_at DESC, id DESC)`.

## Ограничения первой версии

- До 4 000 символов в сообщении.
- До 99 приглашённых участников при создании группы.
- Файл до 25 MB и только из общего списка разрешённых MIME-типов.
- URL файла временный; его нельзя хранить во frontend state дольше `expiresInSeconds`.
- В первой версии нет реакций, presence/typing и удаления сообщений.
