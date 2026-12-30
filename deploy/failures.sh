#!/usr/bin/env bash
# What visitors notice when something breaks: DeepL and R2 that never answer, mails that can't be sent, and a
# backend that is off.
# Uses a throwaway copy of the production setup (test/stack.sh).
#   BACKEND_TAG=main NLP_TAG=main IDENTITY_TAG=main deploy/failures.sh
set -euo pipefail
cd "$(dirname "$0")"

project=lyricsync-prod-failures
edge=172.30.85
export COMPOSE_PATH_SEPARATOR=: COMPOSE_FILE=compose.yaml:test/outside.yaml
source test/stack.sh

docker volume create "$project-postgres" >/dev/null
dc up -d --wait --quiet-pull
dc exec -T postgres psql -q -U lyricsync -d lyricsync -v ON_ERROR_STOP=1 -v songs=50 < test/songs.sql

# visitors <seconds> <where they go> <number of songs>
visitors() {
  docker run --rm -i --network "${project}_edge" -e DURATION="$1s" -e ORIGIN="$2" -e SONGS="$3" grafana/k6:2.4.0 run --quiet - < test/visitors.js
}
password="Linden-$(secret)-42"
upload() { dc exec -T outside python - "$1" anna@example.com "$password" < test/upload.py; }
healthy() { [ "$(docker inspect "$(dc ps -q backend)" --format '{{.State.Health.Status}} {{.RestartCount}}')" = "healthy 0" ]; }

# --- mails can't be sent; the end of this script looks for the mail ---
dc exec -T outside python - "$password" <<'PY'
import json, sys, time, urllib.request
form = json.dumps({"email": "anna@example.com", "password": sys.argv[1]}).encode()
urllib.request.urlopen(urllib.request.Request("http://traefik/api/auth/signup", form,
    {"Origin": "https://lyricsync.test", "Content-Type": "application/json"}), timeout=5)
time.sleep(3)
urllib.request.urlopen("http://localhost:9002/works")
PY
[ "$(sql "SELECT count(*) FROM identity.event_publication WHERE event_type LIKE '%MailRequested'")" = 1 ] || fail "the mail isn't waiting"
ok "Resend is down: people can still sign up, and the mail waits"
sql "UPDATE identity.account SET role = 'ADMIN'" >/dev/null   # the uploads below need an admin; test.sh tests the real way

# --- DeepL never answers ---
visitors 10 http://backend:8080 50 >/dev/null 2>&1 || true   # a backend that has just started is slow; that isn't DeepL's fault
visitors 60 http://backend:8080 50 > "$work/visitors" 2>&1 & reading=$!
read -r status _ _ song <<< "$(upload 1)"
[ "$status" = 201 ] || fail "the upload got $status"
for _ in $(seq 90); do
  state=$(sql "SELECT status FROM catalog.song WHERE id = '$song'")
  [ "$state" = PROCESSING ] || break
  sleep 1
done
[ "$state" = READY_FOR_REVIEW ] || fail "without DeepL the song became $state"
[ "$(sql "SELECT count(*) FROM catalog.song_line WHERE song_id = '$song' AND contextual_translation IS NOT NULL")" = 0 ] || fail "who translated this?"
wait "$reading" || { cat "$work/visitors"; fail "visitors noticed that DeepL is down"; }
healthy || fail "the backend isn't healthy without DeepL"
ok "DeepL is silent: the song is analysed without English lines, and visitors notice nothing"

# --- R2 never answers ---
dc exec -T outside python -c 'import urllib.request; urllib.request.urlopen("http://localhost:9000/silent")'
before=$(sql "SELECT count(*) FROM catalog.song")
visitors 50 http://backend:8080 50 > "$work/visitors" 2>&1 & reading=$!
upload 8 | tee "$work/uploads"
awk '$1 != 503 || $3 == "-" || $2 > 8 {bad = 1} END {exit bad || NR != 8}' "$work/uploads" || fail "an upload didn't get a quick 503 with Retry-After"
[ "$(tail -1 "$work/uploads" | awk '{print ($2 < 1)}')" = 1 ] || fail "the last upload still waited for R2"
[ "$(sql "SELECT count(*) FROM catalog.song")" = "$before" ] || fail "a refused upload left a song behind"
wait "$reading" || { cat "$work/visitors"; fail "visitors noticed that R2 is down"; }
healthy || fail "the backend isn't healthy without R2"
ok "R2 is silent: uploads get a 503 within seconds, later ones at once, and visitors notice nothing"

# --- the backend is off, with Cloudflare's cache in front ---
visitors 10 http://outside 5 >/dev/null 2>&1 || true   # fills the cache with five songs
page() { dc exec -T outside python - "$1" "$2" <<'PY'
import sys, urllib.error, urllib.request
try:
    answer = urllib.request.urlopen(urllib.request.Request("http://localhost/" + sys.argv[2], method=sys.argv[1]))
except urllib.error.HTTPError as error:
    answer = error
print(answer.status, answer.headers.get("Cf-Cache-Status", ""))
PY
}
[ "$(page GET api/songs/lied-1)" = "200 HIT" ] || fail "the cache doesn't keep a song: $(page GET api/songs/lied-1)"
visitors 40 http://outside 5 > "$work/visitors" 2>&1 & reading=$!
dc stop backend
page DELETE "" >/dev/null   # every copy is a day old now
[ "$(page GET api/songs/lied-1)" = "200 STALE" ] || fail "a cached song doesn't open while the backend is off: $(page GET api/songs/lied-1)"
[ "$(page GET api/songs/lied-40)" = "502 MISS" ] || fail "the backend isn't really off"
dc up -d --wait backend
wait "$reading" || { cat "$work/visitors"; fail "visitors noticed the restart of the backend"; }
[ "$(page GET api/songs/lied-40)" = "200 MISS" ] || fail "the backend doesn't answer after its restart"
ok "the backend was off and started again: songs in Cloudflare's cache stayed open, no request failed"

# --- the mail from the beginning ---
dc exec -T outside python - <<'PY' || fail "the mail never arrived"
import json, sys, time, urllib.request
for _ in range(150):
    mails = json.load(urllib.request.urlopen("http://localhost:9002/mails"))
    if mails:
        sys.exit(len(mails) != 1 or mails[0]["to"] != ["anna@example.com"]
                 or "https://lyricsync.test/verify-email#token=" not in mails[0]["text"])
    time.sleep(1)
sys.exit(1)
PY
[ "$(sql "SELECT count(*) FROM identity.event_publication")" = 0 ] || fail "something still waits in the outbox"
ok "the waiting mail arrived once Resend worked again, and only once"
