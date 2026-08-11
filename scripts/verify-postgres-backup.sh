#!/bin/sh
set -eu
if [ "$#" -ne 1 ]; then echo "Usage: $0 backups/<timestamp>/postgres.dump"; exit 2; fi
NETWORK="${COMPOSE_PROJECT_NAME:-teeth-tech-crm}_backend-network"
docker run --rm --network "$NETWORK" -e PGPASSWORD="$POSTGRES_PASSWORD" -v "$(pwd)/$1:/backup.dump:ro" postgres:15-alpine sh -c 'createdb -h postgres-db -U postgres teethtech_restore_check && pg_restore -h postgres-db -U postgres -d teethtech_restore_check /backup.dump && psql -h postgres-db -U postgres -d teethtech_restore_check -c "SELECT COUNT(*) FROM flyway_schema_history" && dropdb -h postgres-db -U postgres teethtech_restore_check'
echo "Restore verification passed"
