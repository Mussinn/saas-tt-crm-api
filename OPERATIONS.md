# TeethTech CRM — эксплуатация

## Обязательные секреты

Production запускается только с заданными `POSTGRES_PASSWORD`, `REDIS_PASSWORD`, `MINIO_ROOT_USER`,
`MINIO_ROOT_PASSWORD`, `JWT_SECRET`, `INTEGRATION_API_KEY` и
`APP_CORS_ALLOWED_ORIGINS`.
`JWT_SECRET` должен быть одинаковым у всех экземпляров backend. Новые внешние системы получают отдельные
ключи через `/admin/integration-keys`; общий env-ключ оставлен только для миграционного периода.

## Проверки

- readiness: `/api/v1/actuator/health/readiness`
- полное состояние: `/api/v1/actuator/health`
- Prometheus: `/api/v1/actuator/prometheus` (защищён Bearer JWT; публичными остаются только health probes)
- важные метрики: `crm_outbox_pending`, `crm_outbox_dead_letter`

Алерт обязателен для `health != UP`, роста HTTP 5xx и `crm_outbox_dead_letter > 0`.

Email использует `MAIL_*`, Telegram — `TELEGRAM_BOT_TOKEN`. Доставка выполняется через outbox;
события `DEAD_LETTER` требуют устранения причины и повторной обработки администратором.

Входящие сообщения Telegram принимаются на `/api/v1/integrations/telegram/webhook`. Для legacy-конфигурации
значение `TELEGRAM_WEBHOOK_SECRET` передаётся Telegram как `secret_token`; backend сверяет его с
заголовком `X-Telegram-Bot-Api-Secret-Token`. Секрет допускает только `A-Z`, `a-z`, `0-9`, `_` и `-`.

Telegram также можно настроить во время работы через ADMIN API `/api/v1/admin/integrations/telegram`.
Токен, webhook URL, команды и состояние хранятся в БД; токен и webhook secret зашифрованы AES-GCM.
Для шифрования задайте `TELEGRAM_SETTINGS_ENCRYPTION_KEY` (случайная строка не короче 32 байт).
Если переменная отсутствует, временно используется `JWT_SECRET`; для production рекомендуется отдельный ключ.
Токен создаётся через BotFather и передаётся в `PUT /token`, а webhook secret генерируется endpoint-ом
`POST /webhook-secret/regenerate`. `POST /connect` регистрирует webhook и команды без перезапуска backend.
Пользовательская привязка выполняется через `POST /api/v1/notifications/telegram-link`: одноразовая ссылка
действует 10 минут (настраивается `TELEGRAM_LINK_TTL_MINUTES`). После перехода Telegram передаёт backend
реальный `chat.id`; ручная подмена `telegramChatId` через настройки уведомлений игнорируется.

## Резервные копии

```bash
chmod +x scripts/*.sh
BACKUP_DIR=/secure/backups ./scripts/backup.sh
./scripts/verify-postgres-backup.sh /secure/backups/<timestamp>/postgres.dump
```

Копируются PostgreSQL и содержимое MinIO. Ротация по умолчанию — 14 дней, меняется через
`BACKUP_RETENTION_DAYS`. Проверку восстановления необходимо запускать регулярно отдельным cron job.

## Обновление

Перед обновлением выполнить backup, затем `docker compose -f docker-compose.prod.yml pull` и
`docker compose -f docker-compose.prod.yml up -d`. Flyway применяет только новые миграции; изменять уже
применённые SQL-файлы запрещено.
