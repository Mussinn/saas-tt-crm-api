#!/usr/bin/env bash

set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
EXPORT_NAME="${1:-teethtech-env}"

if [[ "$EXPORT_NAME" = /* ]]; then
  DEST_DIR="$EXPORT_NAME"
else
  DEST_DIR="${PROJECT_DIR}/../${EXPORT_NAME}"
fi

mkdir -p "${DEST_DIR}/docker/postgres"
mkdir -p "${DEST_DIR}/docker/redis"

cp "${PROJECT_DIR}/docker-compose.frontend.yml" "${DEST_DIR}/docker-compose.yml"
cp "${PROJECT_DIR}/docker/postgres/Dockerfile" "${DEST_DIR}/docker/postgres/Dockerfile"
cp "${PROJECT_DIR}/docker/redis/Dockerfile" "${DEST_DIR}/docker/redis/Dockerfile"

if [[ -f "${PROJECT_DIR}/.env" ]]; then
  cp "${PROJECT_DIR}/.env" "${DEST_DIR}/.env"
else
  echo "Предупреждение: ${PROJECT_DIR}/.env не найден; скопирован только шаблон." >&2
fi

if [[ -f "${PROJECT_DIR}/.env.example" ]]; then
  cp "${PROJECT_DIR}/.env.example" "${DEST_DIR}/.env.example"
fi

echo "Docker-файлы скопированы в: ${DEST_DIR}"
echo ""
find "${DEST_DIR}" -maxdepth 3 -type f | sort
echo ""
echo "Backend будет скачан из Docker Hub: erkebulanzh/teeth-tech-crm:latest"
echo "Запуск: docker compose --env-file .env pull && docker compose --env-file .env up -d"
