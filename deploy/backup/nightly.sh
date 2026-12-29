#!/bin/sh
# One backup every night at 02:30 UTC, tried up to three times.
set -u
touch /tmp/last-good-backup   # a new container has time until the first night is over

while :; do
  sleep $(( (9000 - $(date +%s) % 86400 + 86399) % 86400 + 1 ))
  for attempt in 1 2 3; do
    backup && break
    echo "Backup: attempt $attempt of 3 failed" >&2
    [ "$attempt" = 3 ] || sleep 600
  done
done
