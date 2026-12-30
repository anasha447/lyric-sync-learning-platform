# Used by test.sh, failures.sh and load.sh: a throwaway copy of the production setup with random secrets.
# Set first: project (its name), edge (the first three numbers of its network), and COMPOSE_FILE for more files.
work=$(mktemp -d)
secret() { od -An -N16 -tx1 /dev/urandom | tr -d ' \n'; }
cat > "$work/env" <<ENV
BACKEND_TAG=${BACKEND_TAG:-main}
NLP_TAG=${NLP_TAG:-main}
IDENTITY_TAG=${IDENTITY_TAG:-main}
POSTGRES_VOLUME=$project-postgres
EDGE_NETWORK=$edge
POSTGRES_PASSWORD=$(secret)
APP_DB_PASSWORD=$(secret)
IDENTITY_DB_PASSWORD=$(secret)
PUBLIC_ORIGIN=https://lyricsync.test
TOKEN_SIGNING_KEY=$(openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 | openssl pkcs8 -topk8 -nocrypt -outform DER 2>/dev/null | base64 | tr -d '\n')
RESEND_API_KEY=none
RESEND_BASE_URL=https://resend.invalid
MAIL_FROM="lyricsync <hello@lyricsync.test>"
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
