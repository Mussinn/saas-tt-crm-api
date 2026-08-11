# Пайплайн выпуска клиентских лицензий

Генератор читает `private.pem`, `public.pem` и шаблон `license.json` из закрытой RSA-папки, формирует новый JSON, подписывает его RSA/SHA-256 и сразу проверяет подпись публичным ключом.

## Структура результата

```text
license-deliveries/
├── clients/<client>/<YYYYMMDD-HHMMSS-microseconds>/
│   ├── config/{license.json,license.lic,public.pem}
│   ├── .env
│   ├── docker-compose.yml
│   ├── docker-compose.prod.yml
│   ├── docker-compose.frontend.yml
│   ├── MANIFEST.sha256
│   └── README.txt
└── logs/<YYYY-MM-DD>/<client>/<run-id>.log
```

`private.pem` не копируется клиенту. `.env` копируется из корня основного проекта без генерации новых паролей, поэтому PostgreSQL, Redis и MinIO сохраняют одинаковые credentials между выдачами. Каждая выдача получает новую версию и не перезаписывает предыдущую.

Перед выпуском генератор проверяет обязательные значения и формат `JWT_SECRET`. Другой исходный файл можно указать через `--env-file /path/to/client.env`. Исходный файл не изменяется; `BACKEND_IMAGE` и лицензионные пути обновляются только в клиентской копии.

## Выпуск из RSA-папки

```bash
cd /Users/musinerkebulan/main/IT/TeethTech-CRM-project/rsa
chmod 600 private.pem
chmod +x generate-client-package.sh
./generate-client-package.sh \
  --client "Zein Dent" \
  --expires-at "2027-07-23" \
  --windows-machine-guid "4c8a35f6-9ac5-4af8-b4fa-61cc752d77da"
```

Дата без времени становится `23:59:59`. `MachineGuid` не зависит от Wi-Fi, Hyper-V и MAC Docker-контейнера.

Клиент получает идентификатор командой PowerShell:

```powershell
Get-ItemPropertyValue -Path "HKLM:\SOFTWARE\Microsoft\Cryptography" -Name "MachineGuid"
```

Готовый файл для запроса идентификатора находится в закрытой RSA-папке: `get-windows-machine-guid.ps1`.

Можно изменить `clientName`, `expiresAt` и `serverFingerprint` прямо в `rsa/license.json`, затем выполнить:

```bash
./generate-client-package.sh
```

Аргументы имеют приоритет над шаблоном. Справка: `./generate-client-package.sh --help`.

## Запуск у клиента

Передаётся только созданный каталог версии. Внутри него:

```powershell
powershell -ExecutionPolicy Bypass -File .\start-windows.ps1 start
powershell -ExecutionPolicy Bypass -File .\start-windows.ps1 status
powershell -ExecutionPolicy Bypass -File .\start-windows.ps1 logs
```

`start-windows.ps1` читает реальный `MachineGuid` из Windows Registry, сравнивает его с подписанной лицензией и передаёт в контейнер как `SERVER_FINGERPRINT`. Для сохранения Docker volumes используется постоянное имя Compose-проекта, равное имени клиента.

Все compose-файлы монтируют `./config` в `/app/config` только для чтения. Backend повторно проверяет:

- `/app/config/license.json` — клиент, срок и fingerprint;
- `/app/config/license.lic` — подпись JSON;
- `/app/config/public.pem` — публичный ключ проверки.

## Контроль и безопасность

До упаковки выполняется `openssl dgst -sha256 -verify`. При несовпадении ключей или подписи пакет не создаётся. `MANIFEST.sha256` проверяется командой `shasum -a 256 -c MANIFEST.sha256`.

Лог содержит клиента, срок, fingerprint, путь результата и итог проверки, но не приватный ключ и не пароли. `license-deliveries/` исключён из Git. `private.pem` должен оставаться только у владельца продукта с правами `600`.

Администратор Windows теоретически способен подменить локальный процесс запуска. Защита от намеренного обхода и удалённая блокировка требуют отдельного online-сервера активации; текущая схема является offline-привязкой.
