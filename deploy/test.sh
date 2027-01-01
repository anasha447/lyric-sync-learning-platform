#!/usr/bin/env bash
# Starts the production setup with throwaway secrets and tries what matters: missing secrets, closed doors,
# a crash, a backup and a restore. Uses its own names, so it can't touch the live or the local stack.
#   BACKEND_TAG=main NLP_TAG=main IDENTITY_TAG=main deploy/test.sh
set -euo pipefail
cd "$(dirname "$0")"

project=lyricsync-prod-test
edge=172.30.83
source test/stack.sh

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
[ "$(grep -c ' unless-stopped 10m ports=0$' "$work/containers")" = 7 ] || fail "a container has no restart, no log limit or an open port"
ok "all seven containers restart, limit their logs and open no port"

status() { dc exec -T traefik wget -S -qO /dev/null "http://localhost$1" 2>&1 | awk '/HTTP\//{print $2; exit}'; }
[ "$(status /api/songs)" = 200 ] || fail "/api/songs doesn't answer"
for path in /.well-known/jwks.json /v3/api-docs /swagger-ui/index.html /actuator/health /media/x; do
  [ "$(status $path)" = 404 ] || fail "$path is reachable"
done
dc exec -T backend wget -qO /dev/null http://localhost:8080/v3/api-docs 2>/dev/null && fail "the API docs are on"
ok "only the public API is reachable, and Swagger is off"

limits=$(for id in $(dc ps -q); do docker inspect "$id" --format '{{.HostConfig.Memory}} {{.HostConfig.MemorySwap}}'; done)
awk '$1 == 0 || $1 != $2 {bad = 1} {sum += $1} END {print "all limits together:", sum / 1048576, "MB"; exit bad || sum > 6 * 1024 ^ 3}' <<< "$limits" \
  || fail "a container has no memory limit, or together they need too much"
ok "every container has a memory limit, and 2 GB stay free on a server with 8 GB"

# 400 requests at once from one address in the network "edge"; prints how many were refused.
#   burst <address> <X-Forwarded-For, where N counts up> [path] [more options for wget]
burst() {
  docker run --rm --network "${project}_edge" --ip "$1" -e FORWARDED="$2" -e TARGET="${3:-/api/limit-test}" -e MORE="${4:-}" --entrypoint sh traefik:v3.7.17 -c '
    seq 400 | xargs -P 20 -I N sh -c "wget -S -qO /dev/null $MORE --header \"X-Forwarded-For: $FORWARDED\" http://traefik$TARGET 2>&1 | grep -q \" 429 \" && echo refused" | wc -l'
}
tunnel=$edge.2
limited() { [ "$1" -gt 100 ] || fail "$2 (refused: $1 of 400)"; }
limited "$(burst $tunnel 203.0.113.7)" "one visitor isn't limited"
listens=$(burst $tunnel 203.0.113.9 /api/listens --post-data=x)
[ "$listens" -gt 300 ] || fail "counting listens has no limit of its own (refused: $listens of 400)"
docker run --rm --network "${project}_edge" --ip $tunnel --entrypoint sh traefik:v3.7.17 -c '
  head -c 30000 /dev/zero | tr "\0" x > /tmp/big
  wget -S -qO /dev/null --post-file=/tmp/big --header "X-Forwarded-For: 203.0.113.10" http://traefik/api/searches 2>&1 | grep -q " 413 "' ||
  fail "a huge message about a search isn't refused"
other=$(docker run --rm --network "${project}_edge" --ip $tunnel --entrypoint sh traefik:v3.7.17 -c \
  'wget -S -qO /dev/null --header "X-Forwarded-For: 203.0.113.8" http://traefik/api/songs 2>&1 | grep -c " 200 "' || true)
[ "$other" = 1 ] || fail "another visitor pays for the first one"
ok "one visitor is limited, the next one isn't"
# Cloudflare adds the real address at the end of whatever the visitor sent
limited "$(burst $tunnel '198.51.100.N, 203.0.113.9')" "a faked address helps a visitor"
limited "$(burst $tunnel '2001:db8:1:2::N')" "many addresses of one IPv6 network help a visitor"
limited "$(burst $edge.9 '198.51.100.N')" "the header is trusted from another container than the tunnel"
ok "faked and changing addresses don't help"

learner_password="Linden-$(secret)-42"
# signs up or logs in through Traefik and prints the status: path, Origin, email address
account() {
  dc exec -T traefik wget -S -qO /dev/null --header "Origin: $2" --header "Content-Type: application/json" \
    --post-data "{\"email\": \"$3\", \"password\": \"$learner_password\"}" "http://localhost/api/auth/$1" > "$work/account" 2>&1 || true
  awk '/HTTP\//{print $2; exit}' "$work/account"
}
[ "$(account signup https://lyricsync.test anna@example.com)" = 201 ] || fail "sign-up doesn't work"
[ "$(grep -ic 'set-cookie:.*secure; httponly' "$work/account")" = 2 ] || fail "the cookies aren't protected: $(cat "$work/account")"
[ "$(account signup https://evil.example ben@example.com)" = 403 ] || fail "another website can sign people up"
for _ in 1 2 3 4 5; do
  [ "$(account login https://lyricsync.test anna@example.com)" = 200 ] || fail "logging in doesn't work: $(cat "$work/account")"
done
# asks as whoever logged in last and prints the status: path
signed_in() {
  dc exec -T traefik wget -S -qO /dev/null --header "Cookie: $(grep -oi 'access_token=[^;]*' "$work/account")" "http://localhost$1" 2>&1 |
    awk '/HTTP\//{print $2; exit}'
}
song=/api/admin/songs/00000000-0000-0000-0000-000000000000
[ "$(signed_in /api/me/learner)" = 200 ] || fail "the backend doesn't accept the login"
[ "$(status /api/me/learner) $(status $song) $(signed_in $song)" = "401 401 403" ] || fail "a door is open: $(status /api/me/learner) $(status $song) $(signed_in $song)"
dc run --rm -T identity --make-admin=anna@example.com --spring.main.web-application-type=none >/dev/null
[ "$(sql "SELECT role FROM identity.account")" = ADMIN ] || fail "the command didn't make an admin"
[ "$(account login https://lyricsync.test anna@example.com) $(signed_in $song)" = "200 404" ] || fail "an admin can't reach the admin area"
ok "a new account gets its learner, and the admin area opens only for an admin"
new_learners() { sql "SELECT count(*) FROM learning.learner JOIN identity.account ON id = account_id"; }
for _ in $(seq 20); do [ "$(new_learners)" = 1 ] && break; sleep 1; done
[ "$(new_learners)" = 1 ] || fail "the new account has no learner"
# somebody else signs up, takes their data along and deletes the account; wget can't send a DELETE
[ "$(account signup https://lyricsync.test carl@example.com) $(signed_in /api/me/export)" = "201 200" ] || fail "a learner can't take their data along"
goodbye="{\"password\": \"$learner_password\"}"
# the sleep keeps the connection open: Traefik gives up on a visitor who hangs up before the answer
deleted=$({ printf 'DELETE /api/auth/account HTTP/1.1\r\nHost: localhost\r\nOrigin: https://lyricsync.test\r\nCookie: %s\r\nContent-Type: application/json\r\nContent-Length: %s\r\nConnection: close\r\n\r\n%s' \
  "$(grep -oi 'refresh_token=[^;]*' "$work/account")" "${#goodbye}" "$goodbye"; sleep 5; } | dc exec -T traefik nc -w 10 localhost 80 | awk '/HTTP\//{print $2; exit}')
[ "$deleted" = 204 ] || fail "deleting an account answers '$deleted'"
learners() { sql "SELECT count(*) FROM learning.learner"; }
for _ in $(seq 20); do [ "$(learners)" = 1 ] && break; sleep 1; done
[ "$(learners) $(signed_in /api/me/learner)" = "1 401" ] || fail "the learner outlives the account"
ok "a learner can take their data along, and a deleted account takes the learner with it"
[ "$(account login https://lyricsync.test anna@example.com)" = 200 ] || fail "deleting one account hurts another"
as() { dc exec -T -e PGPASSWORD="$(grep "^$2=" "$work/env" | cut -d= -f2)" postgres psql -h localhost -U "$1" -d lyricsync -tAc "$3" 2>&1 || true; }
[[ "$(as lyricsync_app APP_DB_PASSWORD "SELECT email FROM identity.account")" == *"permission denied"* ]] || fail "the backend can read the accounts"
[[ "$(as lyricsync_identity IDENTITY_DB_PASSWORD "SELECT title FROM catalog.song")" == *"permission denied"* ]] || fail "the login service can read the songs"
ok "people can sign up and log in, only on our site, and neither service can read the other's tables"

# a table lock keeps one request waiting while the backend gets the signal to stop
sql "BEGIN; LOCK TABLE catalog.song IN ACCESS EXCLUSIVE MODE; SELECT pg_sleep(6); COMMIT" >/dev/null &
sleep 1
status "/api/songs?page=7" > "$work/open-request" &
open=$!
sleep 1
dc stop backend
wait "$open" || true
[ "$(cat "$work/open-request")" = 200 ] || fail "an open request was cut off: $(cat "$work/open-request")"
dc up -d --wait backend
ok "the backend finishes an open request before it stops"

queue() { dc exec -T rabbitmq rabbitmqctl -q list_queues name "$2" | awk -v q="$1" '$1 == q {print $2}'; }
analysed() { dc logs nlp | grep -oE 'Analysed song [0-9a-f-]+' | sort -u | wc -l; }
# the longest song an upload may have, and two shorter ones, so there is work left when the service stops
dc exec -T nlp python - <<'PY'
import asyncio, json, os, uuid
import aio_pika

async def main():
    broker = await aio_pika.connect(host=os.environ["RABBITMQ_HOST"], login=os.environ["RABBITMQ_USER"],
                                    password=os.environ["RABBITMQ_PASSWORD"])
    async with broker:
        exchange = await (await broker.channel()).get_exchange("lyricsync")
        for lines in (1000, 300, 300):
            song = {"songId": str(uuid.uuid4()), "runId": str(uuid.uuid4()),
                    "lines": [{"index": i, "text": "Ich rufe dich heute Abend wieder an, weil du mir fehlst. " * 3} for i in range(lines)]}
            await exchange.publish(aio_pika.Message(json.dumps(song).encode()), "song.ingested")

asyncio.run(main())
PY
for _ in $(seq 20); do [ "$(queue nlp.song-ingested messages_unacknowledged)" = 1 ] && break; sleep 0.5; done
dc stop nlp
[ "$(queue nlp.song-ingested messages_ready)" -ge 1 ] || fail "the word analysis had no work left, so its stop wasn't tested"
dc up -d --wait nlp
for _ in $(seq 180); do [ "$(analysed)" = 3 ] && break; sleep 1; done
[ "$(analysed)" = 3 ] || fail "only $(analysed) of 3 songs were analysed"
[ "$(docker inspect "$(dc ps -q nlp)" --format '{{.RestartCount}}')" = 0 ] || fail "the word analysis died on a long song"
ok "a stopped word analysis loses no song, and the longest song fits into its memory"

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

dc stop backend identity
sql "DROP DATABASE lyricsync WITH (FORCE)" postgres
started=$(date +%s)
dc exec -T backup restore
echo "restored in $(( $(date +%s) - started )) seconds"
[ "$(counts)" = "$before" ] || fail "the restored database differs: $(counts), expected $before"
[ "$(sql "SELECT name FROM catalog.artist")" = "Käthe's Chor" ] || fail "the restored text differs"
dc up -d --wait backend identity
[ "$(status /api/songs)" = 200 ] || fail "the app doesn't work with the restored database"
[ "$(account login https://lyricsync.test anna@example.com)" = 200 ] || fail "the restored account can't log in"
ok "the lost database is back, complete, and the app works with it"

dc down -v --timeout 5 >/dev/null 2>&1
docker volume inspect "$project-postgres" >/dev/null 2>&1 || fail "\"down -v\" deleted the database"
ok "\"down -v\" keeps the database"
