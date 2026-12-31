# Production

One server, Docker Compose, no open ports ([ADR-0013](../docs/adr/0013-cloudflare-tunnel.md)). `compose.yaml` here shares nothing with the local stack in the root folder.

## First start

```bash
docker volume create lyricsync-prod-postgres   # by hand, so no Compose command can delete it
cp deploy/.env.example deploy/.env             # fill in every line
chmod 600 deploy/.env
cd deploy
docker compose up -d --wait
```

A missing value stops the start, and the message names it. Postgres and RabbitMQ read their password only the first time. Changing `POSTGRES_PASSWORD` or `RABBITMQ_PASSWORD` later needs a change inside them as well; `APP_DB_PASSWORD` and `IDENTITY_DB_PASSWORD` can simply be changed.

**Dictionary (once):** copy the file from the README's "Fill the dictionary" into a folder, then:

```bash
docker compose run --rm -v /path/to/folder:/import:ro backend \
  --app.dictionary.import-file=/import/german.jsonl.gz --spring.main.web-application-type=none
```

## Accounts

**Make somebody an admin.** They sign up like everybody else first. The new role works after 15 minutes at most, without signing in again. `--remove-admin=` takes it back.

```bash
docker compose run --rm identity --make-admin=<email> --spring.main.web-application-type=none
```

**Mails** go through [Resend](https://resend.com); the free plan sends 100 a day. Verify our domain there, make a key with "Sending access" only, and put both into `.env` (`RESEND_API_KEY`, `MAIL_FROM`). Before the domain is verified, `onboarding@resend.dev` as the sender works, but only to the owner's own address. The log of `identity` warns at 80 mails a day and says when a mail couldn't be sent for an hour.

**Google login** is optional. In the [Google Cloud console](https://console.cloud.google.com), open "Google Auth Platform", make a client of the type "Web application" with the redirect address `<PUBLIC_ORIGIN>/api/auth/google/callback`, ask only for the scopes `openid` and `email`, and put the id and the secret into `.env`. Without them the button is hidden.

**Replace the signing key**, once a year or when it may have leaked. Nobody is signed out:

1. In `.env`, move the value of `TOKEN_SIGNING_KEY` to `TOKEN_PREVIOUS_KEY`.
2. Put a new key into `TOKEN_SIGNING_KEY`: `openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 | openssl pkcs8 -topk8 -nocrypt -outform DER | base64 -w0`
3. `docker compose up -d --wait identity`. New tokens use the new key; the old ones stay valid.
4. After 15 minutes every old token is over. Empty `TOKEN_PREVIOUS_KEY` and run step 3 again.

If the old key **has** leaked, skip step 1: its tokens stop working at once, and every browser gets a new one by itself.

## Backups

Every night at 02:30 UTC the container `backup` saves the database with [restic](https://restic.net), encrypted, into the private R2 bucket `lyricsync-backups`, and removes backups older than 14 days. It becomes `unhealthy` when the last good backup is older than 26 hours. Songs' audio isn't in it; those files are only in the audio bucket.

**Keep `BACKUP_PASSWORD` outside the server too.** Without it nobody can read the backups.

```bash
docker compose exec backup backup            # one more backup, now
docker compose exec backup restic snapshots  # what there is
```

**Practise a restore** once a month, without touching the live database:

```bash
docker compose exec backup restore latest practice
docker compose exec backup dropdb practice
```

Measured on 30 December 2026 on a PC, with the full dictionary (132 MB) and a local repository: 7 seconds to save, 7 seconds to restore. To and from R2 it takes longer.

## When the database is lost

`restore` only writes into an empty database. On a new server, start the database and the backup container alone first; otherwise the services fill the empty database with their tables.

```bash
docker volume create lyricsync-prod-postgres
docker compose up -d --wait postgres backup
docker compose exec backup restore           # or: restore <snapshot>
docker compose up -d --wait
```

On a server where a damaged database is still there, stop the two services and keep the old one until the restore worked:

```bash
docker compose stop backend identity
docker compose exec postgres psql -U lyricsync -d postgres -c 'ALTER DATABASE lyricsync RENAME TO lyricsync_damaged'
docker compose exec backup restore
docker compose up -d --wait
```

What was learned since the last backup, at most one day, is lost. Accounts that were deleted since then are back: look for `was deleted by its owner` in the logs of the identity-service, if they still exist, and delete those accounts again.

## Memory

A server with 8 GB. Measured on 30 December 2026 on a PC: the full dictionary, 600 songs in the backend's cache, 50 visitors at once without a pause, and the longest song an upload may have.

| Container | Highest | Limit |
|---|---|---|
| backend | 757 MB | 1 GB |
| postgres | 908 MB, most of it file cache that it can give back | 1 GB |
| nlp | 562 MB | 1 GB |
| rabbitmq | 235 MB | 512 MB |
| identity | 288 MB with 24 password checks at once | 512 MB |
| traefik | over 128 MB at 1,200 requests a second (`load.sh`) | 256 MB |
| backup | not measured with R2 | 512 MB |

Together 4.75 GB. The rest is for cloudflared and the system.

## Test

`deploy/test.sh` starts this setup under other names, with random secrets, and tries the missing secrets, the closed doors, the limit per visitor, a stop during open work, a crash, a backup and both restores. CI runs it for every change to the backend, the nlp-service, the web app or this folder.

`deploy/failures.sh` makes DeepL, R2 and the backend fail while visitors read the library. CI runs it too.

`deploy/load.sh` measures how many requests the setup can take. Run it by hand on a computer with 8 cores; the results are in [docs/TRAFFIC.md](../docs/TRAFFIC.md).
