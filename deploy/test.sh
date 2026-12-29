#!/usr/bin/env bash
# Starts the production setup with throwaway secrets and tries what matters: missing secrets, closed doors,
# a crash, a backup and a restore. Uses its own names, so it can't touch the live or the local stack.
#   BACKEND_TAG=main NLP_TAG=main deploy/test.sh
set -euo pipefail
cd "$(dirname "$0")"

project=lyricsync-prod-test
work=$(mktemp -d)
secret() { od -An -N16 -tx1 /dev/urandom | tr -d ' \n'; }
cat > "$work/env" <<ENV
BACKEND_TAG=${BACKEND_TAG:-main}
NLP_TAG=${NLP_TAG:-main}
POSTGRES_VOLUME=$project-postgres
POSTGRES_PASSWORD=$(secret)
APP_DB_PASSWORD=$(secret)
RABBITMQ_PASSWORD=$(secret)
STORAGE_PUBLIC_BASE_URL=https://audio.invalid
R2_ENDPOINT=https://r2.invalid
R2_BUCKET=none
R2_ACCESS_KEY_ID=none
R2_SECRET_ACCESS_KEY=none
DEEPL_API_KEY=none
BACKUP_REPOSITORY=/tmp/repository
BACKUP_ACCESS_KEY_ID=none
BACKUP_SECRET_ACCESS_KEY=none
BACKUP_PASSWORD=$(secret)
ENV

dc() { docker compose -p "$project" --env-file "$work/env" "$@"; }
sql() { dc exec -T postgres psql -U lyricsync -d "${2:-lyricsync}" -v ON_ERROR_STOP=1 -tAc "$1"; }
ok() { echo "ok: $1"; }
fail() { echo "FAILED: $1" >&2; exit 1; }
remove() {
  dc down -v --timeout 5 >/dev/null 2>&1 || true
  docker volume rm "$project-postgres" >/dev/null 2>&1 || true
}
cleanup() {
  local code=$?
  [ "$code" = 0 ] || dc logs --tail 30 || true
  remove
  rm -rf "$work"
  exit "$code"
}
trap cleanup EXIT
remove   # what a stopped run left behind: its volumes have other passwords

for name in $(grep -oE '\$\{[A-Z0-9_]+:\?' compose.yaml | tr -d '${:?' | sort -u); do
  grep -v "^$name=" "$work/env" > "$work/incomplete"
  if message=$(env -u "$name" docker compose -p "$project" --env-file "$work/incomplete" config -q 2>&1); then
    fail "the stack starts without $name"
  fi
  [[ "$message" == *"$name"* ]] || fail "the message doesn't name $name: $message"
done
ok "every missing secret stops the start and is named"

docker volume create "$project-postgres" >/dev/null
dc up -d --wait --quiet-pull
for id in $(dc ps -q); do
  docker inspect "$id" --format '{{.Name}} {{.HostConfig.RestartPolicy.Name}} {{index .HostConfig.LogConfig.Config "max-size"}} ports={{len .HostConfig.PortBindings}}'
done | tee "$work/containers"
[ "$(grep -c ' unless-stopped 10m ports=0$' "$work/containers")" = 6 ] || fail "a container has no restart, no log limit or an open port"
ok "all six containers restart, limit their logs and open no port"

status() { dc exec -T traefik wget -S -qO /dev/null "http://localhost$1" 2>&1 | awk '/HTTP\//{print $2; exit}'; }
[ "$(status /api/songs)" = 200 ] || fail "/api/songs doesn't answer"
for path in /api/admin/songs /v3/api-docs /swagger-ui/index.html /actuator/health /media/x; do
  [ "$(status $path)" = 404 ] || fail "$path is reachable"
done
dc exec -T backend wget -qO /dev/null http://localhost:8080/v3/api-docs 2>/dev/null && fail "the API docs are on"
ok "only the public API is reachable, and Swagger is off"

backend=$(dc ps -q backend)
dc exec -T backend kill 1
for _ in $(seq 60); do
  [ "$(docker inspect "$backend" --format '{{.RestartCount}} {{.State.Health.Status}}')" = "1 healthy" ] && break
  sleep 1
done
[ "$(docker inspect "$backend" --format '{{.RestartCount}} {{.State.Health.Status}}')" = "1 healthy" ] || fail "the backend didn't come back"
ok "the backend starts again after it stopped by itself"

# the row counts of every table, as one text
counts() {
  sql "SELECT string_agg(format('%s.%s=%s', schemaname, tablename,
         (xpath('/row/n/text()', query_to_xml(format('SELECT count(*) AS n FROM %I.%I', schemaname, tablename), false, true, '')))[1]),
         ' ' ORDER BY schemaname, tablename)
       FROM pg_tables WHERE schemaname NOT IN ('pg_catalog', 'information_schema')" "${1:-lyricsync}"
}
sql "INSERT INTO catalog.artist (id, name) VALUES (gen_random_uuid(), 'Käthe''s Chor')" >/dev/null
before=$(counts)
dc exec -T backup backup
dc exec -T backup backup
[ "$(dc exec -T backup sh -c 'restic snapshots --json | grep -o "\"short_id\"" | wc -l' | tr -d '[:space:]')" = 2 ] || fail "there aren't two backups"
if dc exec -T -e RESTIC_PASSWORD=wrong backup backup 2>/dev/null; then fail "a wrong password can open the backups"; fi
dc exec -T backup sh -c 'test -f /tmp/repository/config && ! grep -rqa Chor /tmp/repository' || fail "the backup can be read without the password"
ok "two backups exist, encrypted"

if dc exec -T backup restore 2>/dev/null; then fail "a restore writes into a database that isn't empty"; fi
[ "$(counts)" = "$before" ] || fail "the refused restore changed something"
ok "a restore refuses a database that isn't empty"

dc stop backend
sql "DROP DATABASE lyricsync WITH (FORCE)" postgres
started=$(date +%s)
dc exec -T backup restore
echo "restored in $(( $(date +%s) - started )) seconds"
[ "$(counts)" = "$before" ] || fail "the restored database differs: $(counts), expected $before"
[ "$(sql "SELECT name FROM catalog.artist")" = "Käthe's Chor" ] || fail "the restored text differs"
dc up -d --wait backend
[ "$(status /api/songs)" = 200 ] || fail "the app doesn't work with the restored database"
ok "the lost database is back, complete, and the app works with it"

dc down -v --timeout 5 >/dev/null 2>&1
docker volume inspect "$project-postgres" >/dev/null 2>&1 || fail "\"down -v\" deleted the database"
ok "\"down -v\" keeps the database"
