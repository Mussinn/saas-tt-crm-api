# TeethTech CRM Backend

Backend CRM для зуботехнической лаборатории: клиники и заказы, производственные задачи и workflow,
сотрудники и роли, склад, финансы, файлы, уведомления, аналитика и внешние заявки.

## Технологии

- Java 17, Spring Boot 3.4
- PostgreSQL 15 и Flyway
- Redis
- MinIO (S3-совместимое хранилище)
- JWT, Spring Security
- OpenAPI/Swagger
- Maven, Docker Compose

## Быстрый запуск в Docker

Требуются Docker и Docker Compose.

```bash
cp .env.example .env
docker compose up --build -d
docker compose ps
```

После запуска:

- API: `http://localhost:8081/api/v1`
- Swagger UI: `http://localhost:8081/api/v1/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8081/api/v1/api-docs`
- readiness: `http://localhost:8081/api/v1/actuator/health/readiness`
- MinIO Console: `http://localhost:9001`

Не используйте значения секретов из `.env.example` в production.

Остановка контейнеров без удаления данных:

```bash
docker compose down
```

## Локальный запуск backend

Поднимите PostgreSQL, Redis и MinIO, затем запустите приложение с профилем `dev`:

```bash
docker compose up -d postgres-db redis-cache minio-storage minio-init-buckets
./mvnw spring-boot:run
```

Dev-профиль ожидает PostgreSQL на порту `5433`, Redis на `6380` и MinIO на `9000`.
Flyway автоматически создаёт и обновляет структуру БД.

## Тесты и сборка

```bash
./mvnw test
./mvnw clean package
```

Интеграционные тесты используют Testcontainers и требуют запущенный Docker.
Отчёт JaCoCo после тестов находится в `target/site/jacoco/index.html`.

## Авторизация

Большинство методов требует заголовок:

```http
Authorization: Bearer <access-token>
```

Токен можно получить через `POST /api/v1/auth/login` или session API. Внешняя интеграция входящих
заявок использует отдельный API key. Точные схемы запросов и ограничения доступа показывает Swagger.

В начальных данных есть демонстрационные пользователи. Они предназначены только для разработки;
актуальные адреса и пароль задокументированы непосредственно в миграции `V2__init_data.sql`.

## Структура документации

- [Последовательный список документации](docs/README.md)
- [Архитектура](docs/01-architecture.md)
- [Инструкция пользователя](docs/02-user-guide.md)
- [Роли и производственный workflow](docs/03-workflow-and-roles.md)
- [API и примеры запросов](docs/04-api-guide.md)
- [Выставление счетов: контракт для frontend](docs/05-billing-guide.md)
- [Эксплуатация, backup и обновление](OPERATIONS.md)

## Структура исходного кода

Основной код находится в `src/main/java/kz/teethtech/crm` и разделён по предметным областям:
`identity`, `clinic`, `order`, `workflow`, `dictionary`, `warehouse`, `finance`, `storage`,
`notification`, `analytics` и `integration`.

Миграции БД находятся в `src/main/resources/db/migration`. Уже применённые миграции изменять нельзя —
для изменения схемы или данных создавайте новый файл с очередным номером.
