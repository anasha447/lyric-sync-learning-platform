# The database's own tools in its own version, plus restic: https://restic.net
FROM postgres:16-alpine
RUN apk upgrade --no-cache && apk add --no-cache restic
COPY --chmod=755 backup.sh /usr/local/bin/backup
COPY --chmod=755 restore.sh /usr/local/bin/restore
COPY --chmod=755 nightly.sh /usr/local/bin/nightly
ENV RESTIC_CACHE_DIR=/tmp/restic
USER postgres
# unhealthy when the last good backup is older than 26 hours
HEALTHCHECK --interval=5m --timeout=10s --start-period=10s --retries=1 \
  CMD ["sh", "-c", "test -n \"$(find /tmp/last-good-backup -mmin -1560)\""]
ENTRYPOINT []
CMD ["nightly"]
