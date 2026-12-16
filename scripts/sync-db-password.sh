#!/bin/sh
# Gives the database user the password from .env.
# PostgreSQL only reads POSTGRES_PASSWORD when it creates its volume, so a volume made with
# another .env (a new clone, for example) would refuse the API. No data is changed.
# Usage: sync-db-password.sh [COMPOSE_COMMAND]
set -eu

compose="${1:-docker compose}"
tries=60

# Inside the container the local socket needs no password.
until $compose exec -T db sh -c '
    echo "ALTER ROLE CURRENT_USER PASSWORD :'"'"'password'"'"';" |
    psql -q -v ON_ERROR_STOP=1 -v password="$POSTGRES_PASSWORD" -U "$POSTGRES_USER" -d "$POSTGRES_DB"
' 2>/dev/null; do
    tries=$((tries - 1))
    if [ "$tries" -eq 0 ]; then
        echo "The database did not accept the password from .env. See: make logs SERVICE=db" >&2
        exit 1
    fi
    sleep 1
done
