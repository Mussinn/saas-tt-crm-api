#!/bin/sh
set -eu
BACKUP_DIR="${BACKUP_DIR:-./backups}"
STAMP="$(date +%Y%m%d_%H%M%S)"
mkdir -p "$BACKUP_DIR/$STAMP"
docker compose -f docker-compose.prod.yml exec -T postgres-db pg_dump -U postgres -d teethtech -Fc > "$BACKUP_DIR/$STAMP/postgres.dump"
ARCHIVE_PATH="$(cd "$BACKUP_DIR/$STAMP" && pwd)"
docker compose -f docker-compose.prod.yml run --rm -v "$ARCHIVE_PATH:/backup" --entrypoint /bin/sh minio-init-buckets -c '/usr/bin/mc alias set source http://minio-storage:9000 "$MINIO_ROOT_USER" "$MINIO_ROOT_PASSWORD" >/dev/null && /usr/bin/mc mirror source/"${AWS_S3_BUCKET_NAME:-teethtech-attachments}" /backup/minio'
find "$BACKUP_DIR" -mindepth 1 -maxdepth 1 -type d -mtime "+${BACKUP_RETENTION_DAYS:-14}" -exec rm -rf {} \;
echo "Backup completed: $BACKUP_DIR/$STAMP"
