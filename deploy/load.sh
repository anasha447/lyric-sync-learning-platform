#!/usr/bin/env bash
# How many requests one server can take, measured with k6 on a throwaway copy of the production setup.
# By hand, not in CI: the numbers of a shared machine say nothing. Needs 8 cores: 4 for the server, 4 for k6.
#   BACKEND_TAG=main NLP_TAG=main IDENTITY_TAG=main deploy/load.sh
set -euo pipefail
cd "$(dirname "$0")"

project=lyricsync-prod-load
edge=172.30.84
export COMPOSE_PATH_SEPARATOR=: COMPOSE_FILE=compose.yaml:test/load.yaml
source test/stack.sh

docker volume create "$project-postgres" >/dev/null
dc up -d --wait --quiet-pull 2>/dev/null
dc exec -T postgres psql -q -U lyricsync -d lyricsync -v ON_ERROR_STOP=1 -v songs=3000 < test/songs.sql

# load <steps> <songs>
load() {
  docker run --rm -i --network "${project}_edge" --ip "$edge.2" --cpuset-cpus 4-7 \
    -e STEPS="$1" -e SONGS="$2" -e SECONDS="${SECONDS_PER_STEP:-15}" grafana/k6:2.4.0 run --quiet - < test/load.js
}
echo "Answer sizes:"
dc exec -T backend sh -c 'for p in /api/songs /api/songs/lied-1; do echo "$p $(wget -qO- http://localhost:8080$p | wc -c) bytes"; done'

load 50,100 300 >/dev/null   # Java gets faster while it runs, so the first requests don't count
echo; echo "300 songs, all of them in the backend's memory:"
load "${STEPS_MEMORY:-200,400,600,800,1000,1200}" 300
echo; echo "3,000 songs in random order, most of them read from the database:"
load "${STEPS_DATABASE:-50,100,150,200,300}" 3000
echo; docker stats --no-stream --format '{{.Name}} {{.MemUsage}}' | grep "$project"
[ "$(for id in $(dc ps -q); do docker inspect "$id" --format '{{.RestartCount}}'; done | sort -u)" = 0 ] || fail "a container was killed under the load"
ok "no container was killed"
