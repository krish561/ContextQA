#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
umask 077
name=contextqa-db
volume=contextqa-pg17-data
config=../application-local.properties

if ! podman container exists "$name"; then
    if ! podman volume exists "$volume"; then
        podman volume create "$volume"
    fi
    export POSTGRES_PASSWORD="$(openssl rand -hex 32)"
    podman run -d --name "$name" --restart=unless-stopped \
        -p 127.0.0.1:5432:5432 -v "$volume:/var/lib/postgresql/data" \
        -e POSTGRES_PASSWORD -e POSTGRES_DB=contextqa docker.io/pgvector/pgvector:pg17
    unset POSTGRES_PASSWORD
else
    podman start "$name" >/dev/null
fi

for i in {1..60}; do
    if podman exec "$name" pg_isready -h 127.0.0.1 -U postgres -d contextqa >/dev/null; then break; fi
    sleep 1
done
psql_admin() {
    podman exec -i "$name" psql -X -v ON_ERROR_STOP=1 -U postgres -d contextqa "$@"
}
if [[ "$(psql_admin -Atc "SELECT to_regclass('public.documents') IS NULL")" == t ]]; then
    if [[ ! -f "$config" ]]; then
        printf 'spring.datasource.password=%s\n' "$(openssl rand -hex 32)" > "$config"
    fi
    password=$(sed -n 's/^spring.datasource.password=//p' "$config")
    [[ "$password" =~ ^[0-9a-f]{64}$ ]] || { echo "Expected generated credentials in $config" >&2; exit 1; }
    {
        echo 'BEGIN;'
        echo 'CREATE EXTENSION IF NOT EXISTS vector;'
        printf "CREATE ROLE contextqa_app LOGIN PASSWORD '%s';\n" "$password"
        cat schema.sql
        cat search-index.sql
        echo 'GRANT USAGE ON SCHEMA public TO contextqa_app;'
        echo 'GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO contextqa_app;'
        echo 'COMMIT;'
    } | psql_admin
fi
psql_admin -c "SELECT current_database(), extversion AS pgvector FROM pg_extension WHERE extname='vector';"
