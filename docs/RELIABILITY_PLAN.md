# Reliability plan

What we do before accounts (Sprint 5) to make lyricsync fast, safe and hard to break **on one small server** (4 vCPU, 8 GB). No second server and no new paid service.

## Decisions

| Topic | Decision | Why |
|---|---|---|
| Copies | One backend copy | Enough for the launch. Nothing important lives only in memory, so a second copy can be added later |
| Redis | Not now | With one copy, the backend's own memory (Caffeine) is faster and can't fail separately ([ADR-0011](adr/0011-caching-strategy.md)) |
| Fewer requests | Cloudflare keeps published songs for a day and deletes them when a song is published, changed or unpublished | One response holds the lines, translations, words and meanings, so one cached copy covers them all |
| Server hidden | Reachable only through a Cloudflare Tunnel, no open web ports | Nobody can go around Cloudflare's cache and limits ([ADR-0013](adr/0013-cloudflare-tunnel.md)) |
| Rate limits | Cloudflare (login and sign-up), Traefik (per visitor), the app (per account) | Each one sees something the others can't |
| Outside services | Time limits everywhere, circuit breakers (Resilience4j) for DeepL and R2; mails wait in the outbox instead, because nobody waits for them | A slow service must not block our threads |
| Coupling | Loose: module events and queues stay; no extra services | Parts can fail and change separately |

## When something fails

| Down | What happens |
|---|---|
| Backend, or a restart | Cloudflare keeps serving songs it already has, for up to 7 days. Uploads, login and reviews wait |
| Cloudflare's purge API | The request is saved and sent again every minute |
| DeepL | The song goes on without English lines and can be analysed again later |
| The database, or the whole server | It is restored from last night's backup ([steps](../deploy/README.md)); at most one day of changes is lost |
| R2 | The upload stops quickly with "try again later"; no half-saved song remains |

**How long we wait:** DeepL gets 5 seconds to connect, 20 seconds per request and about a minute per song. R2 gets 2 seconds to connect, 5 seconds to say whether a file exists, and 2 minutes for an upload of up to 20 MB.

**When we stop asking:** a circuit breaker opens when at least half of the last 10 calls (and at least 5) failed. Then calls fail at once, and after a minute one call tests the service again. No answer, 429 and 5xx count as failures. A refused key or used-up DeepL characters don't: waiting can't repair those. Prometheus shows the state as `resilience4j_circuitbreaker_state`.

An unpublished song can stay visible for about 11 minutes in a browser that opened it before: we can't clear a learner's browser.

## Order of work

1. **REL-9, REL-1, REL-2:** first the checks, then the things they check.
2. **OPS-1:** the production setup, before a server is rented, so an empty server costs nothing.
3. **REL-3 to REL-8.** The server (**OPS-2**) can come at any time after OPS-1. Until login protects uploading, only the owner can open the site.
4. **LRN-1**, then login (Sprint 5: ID-5.1, ID-5.2, BE-5.3, ID-5.9, FE-5.6).
5. The rest of the backend, then **OPS-2 to OPS-4**, then the rest of the pages, the public launch, and **LRN-3** (order: PROJECT_SPEC 12). OPS-2 can come earlier. OPS-3 and OPS-4 stay before the launch.

## Tickets

| Ticket | What |
|---|---|
| **REL-1** Lyrics file module | One module decodes, parses and validates. Files up to 200 KB and lines up to 500 characters; a pattern that stays fast on long lines |
| **REL-2** Safer local stack | Traefik listens on 127.0.0.1 only; one database user for migrations and one for the app; updated backend base image |
| **REL-3** Stuck songs and huge pages | PROCESSING for over an hour becomes FAILED; a page above 1,000 gets a 400; empty pages aren't cached |
| **REL-4** Time limits and circuit breakers | DeepL and R2, with metrics |
| **REL-5** Publish, unpublish and library freshness | Two admin endpoints; one module clears our cache and Cloudflare's, through an outbox; tested with a fake Cloudflare. A new dictionary import clears the caches too |
| **REL-6** Limits and clean shutdown | Rate limit per real visitor, memory limits for each container, open requests finish before a stop, time limits for database queries, a fixed number of connections |
| **REL-7** Load and failure tests | k6: cached load, backend restart, DeepL and R2 down |
| **REL-8** Player fixes | One player module; timeline drag keeps auto-scroll; an error with "Try again" when audio fails; the wave eases out; Tab stays in the open sheet |
| **REL-9** Cleanup | CI also tests `compose.yaml` and waits for the end-to-end test before a deploy; Dependabot watches npm and uv; `open-in-view` off; one retry when two uploads collide; stale comments |
| **OPS-1** Production setup | A Compose file for the server: restart after a crash, limited logs, no default passwords, an encrypted nightly backup and a tested restore |
| **OPS-2** The server | A new VM with the Tunnel, a firewall, automatic security updates; the site opens only for the owner |
| **OPS-3** Updates with a way back | Deploy, check the health, return to the old version if it fails; clear Cloudflare's copies when the song JSON changes |
| **OPS-4** Alarms and Cloudflare's rules | Alarms for dead letters, disk, memory and downtime; the cache and rate-limit rules |

**In Sprint 5:** wrong passwords per email address are counted in PostgreSQL and slow the next try down. They don't lock the account, because a stranger could then lock out its owner.

**At launch:** security headers on the web app, and the measurements below.

## Known problems in the Docker images

Checked on 29 December 2026, high and critical alerts of the image scan. Nothing critical was open.

| Where | Found | Decision |
|---|---|---|
| Backend: openssl, busybox, sqlite | Repaired versions exist, but not in the base image yet | Fixed in REL-2: every build installs the repaired system packages |
| nlp-service: setuptools, msgpack, urllib3 | Old copies inside `pip` | Fixed in REL-2: `pip` isn't in the image any more, the service never installs anything |
| nlp-service: util-linux, sqlite, glibc, ncurses, systemd, perl, dpkg, acl | Debian has no repaired version yet | Accepted for now: the service isn't reachable from outside and runs without root rights. Look again once per sprint |

The build stops for critical problems that have a repair.

## What we accept

One server means that login and reviews are down while it is broken, and that up to one day of learning progress can be lost when a backup is restored.

## How we know it works

- At least 90% of song requests never reach the backend (measured at launch, on Cloudflare).
- Restarting the backend: songs that are already cached still open (`deploy/failures.sh`, in CI).
- DeepL or R2 down: the backend stays healthy and answers other requests (`deploy/failures.sh`, in CI).
- The load we can take is measured in [TRAFFIC.md](TRAFFIC.md).
