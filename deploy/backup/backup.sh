#!/bin/sh
# Saves the database, encrypted, and removes backups older than 14 days.
set -eu

if [ -z "$(psql -tAc "SELECT to_regclass('catalog.song')")" ]; then
  echo "Backup: the database has no tables yet, so there is nothing to save" >&2
  exit 1
fi

# exit code 10 means "no repository there"; any other problem, such as a wrong password, must not create one
code=0
problem=$(restic cat config 2>&1 >/dev/null) || code=$?
if [ "$code" = 10 ]; then
  restic init
elif [ "$code" != 0 ]; then
  echo "$problem" >&2
  exit "$code"
fi

# restic runs pg_dump itself, so a dump that breaks off is never saved as a good one.
# -Z0: restic compresses, and an uncompressed dump lets it store only what changed
restic backup --quiet --host lyricsync --stdin-filename lyricsync.dump --stdin-from-command -- pg_dump -Fc -Z0

# counts back from the newest backup, so nothing disappears while backups fail
restic forget --quiet --host lyricsync --keep-within 14d --prune
restic check --quiet

touch /tmp/last-good-backup
echo "Backup: done"
