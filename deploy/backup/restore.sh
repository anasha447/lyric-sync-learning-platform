#!/bin/sh
# restore [snapshot] [database]: loads a backup into an EMPTY database and checks it.
# Defaults: the latest backup, the live database. An unknown database is created.
set -eu
set -o pipefail
snapshot="${1:-latest}"
export PGDATABASE="${2:-$PGDATABASE}"

if [ -z "$(psql -d postgres -tA -v db="$PGDATABASE" <<'SQL'
SELECT 1 FROM pg_database WHERE datname = :'db'
SQL
)" ]; then
  createdb "$PGDATABASE"
fi

tables="SELECT count(*) FROM pg_tables WHERE schemaname NOT IN ('pg_catalog', 'information_schema')"
if [ "$(psql -tAc "$tables")" != 0 ]; then
  echo "Restore: the database \"$PGDATABASE\" isn't empty, so nothing was changed" >&2
  exit 1
fi

# all or nothing. Rights aren't in here: the backend gives them to its user at every start
restic dump --host lyricsync "$snapshot" /lyricsync.dump \
  | pg_restore --exit-on-error --single-transaction --no-owner --no-privileges -d "$PGDATABASE"

version=$(psql -tAc "SELECT max(version::int) FROM public.flyway_schema_history WHERE success")
songs=$(psql -tAc "SELECT count(*) FROM catalog.song")
entries=$(psql -tAc "SELECT count(*) FROM dictionary.dictionary_entry")
[ -n "$version" ] || { echo "Restore: the migration history is missing" >&2; exit 1; }
echo "Restore: done. Database \"$PGDATABASE\", version $version, $songs songs, $entries dictionary entries"
