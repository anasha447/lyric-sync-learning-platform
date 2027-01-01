# Architecture

How lyricsync is put together. The why behind each choice is in [docs/adr](adr/); the words used here are defined in [GLOSSARY.md](../GLOSSARY.md).

## 1. System context

```mermaid
flowchart LR
    learner([Learner / Guest])
    admin([Admin])
    subgraph lyricsync
        app[lyricsync platform]
    end
    r2[(Cloudflare R2 + CDN<br/>audio)]
    deepl[DeepL API Free<br/>line translations]
    kaikki[kaikki.org<br/>Wiktionary extract]
    resend[Resend<br/>emails]
    google[Google<br/>login]
    grafana[Grafana Cloud<br/>metrics + logs]

    learner -->|listens, taps, reviews| app
    admin -->|uploads, reviews, publishes| app
    learner -.->|streams audio, cached by browser + CDN| r2
    app -->|stores audio| r2
    app -->|once per line, at ingestion| deepl
    app -->|one-off import| kaikki
    app -->|verification + reset mails| resend
    app -->|Google login, only when chosen| google
    app -->|telemetry| grafana
```

Learners never cause a call to DeepL or kaikki.org; those, and the AI on Cloudflare ([ADR-0016](adr/0016-ai-second-opinion.md)), run only during ingestion or import ([ADR-0010](adr/0010-no-external-calls-at-runtime.md)).

## 2. Apps

```mermaid
flowchart TB
    browser([Browser])
    edge[Cloudflare edge<br/>one origin]
    traefik[Traefik<br/>routing, rate limits]
    web[web<br/>Next.js on Workers]
    backend[backend<br/>Spring Boot + Modulith]
    identity[identity-service<br/>Spring Boot]
    nlp[nlp-service<br/>FastAPI + spaCy]
    pg[(PostgreSQL<br/>schema per module)]
    mq{{RabbitMQ}}

    browser --> edge
    edge -->|/*| web
    edge -->|/api/* through a Tunnel| traefik
    traefik -->|/api/auth/*| identity
    traefik -->|/api/*| backend
    backend -->|verifies JWT via JWKS| identity
    backend <--> pg
    identity <--> pg
    backend <-->|song.ingested / song.analyzed| mq
    nlp <--> mq
    identity -->|account.created / account.deleted| mq
```

| App | Owns | Talks to |
|---|---|---|
| `web` | All UI, guest data in the browser; runs on Cloudflare Workers ([ADR-0012](adr/0012-web-on-cloudflare-workers.md)) | backend and identity through the same origin (`/api/*`) |
| `backend` | catalog, dictionary, learning and statistics modules | Postgres, RabbitMQ, R2, DeepL, Workers AI |
| `identity-service` | Accounts, passwords, tokens, verification mails | Postgres, RabbitMQ, Resend |
| `nlp-service` | Tokens, lemmas, morphology, separable verbs | RabbitMQ (stateless); `/analyze` over HTTP only for tests, without a public route |

## 3. Inside the backend

```mermaid
flowchart LR
    subgraph backend [backend · one JVM]
        direction LR
        catalog[catalog<br/>songs, lines, tokens,<br/>ingestion, publishing]
        dictionary[dictionary<br/>entries, forms]
        learning[learning<br/>learner, saved words,<br/>sightings, review cards, days]
        statistics[statistics<br/>listens, lookups and<br/>replays per day]
    end
    catalog -->|links tokens via API| dictionary
    learning -->|reads lines via API| catalog
    statistics -->|asks which words and lines are real| catalog
    learning -->|reads entries via API| dictionary
```

Every module has the same internal shape:

```
<module>/
├── domain/            pure Java: rules, no Spring or JPA
│   └── model/         records
│       └── enums/
├── application/
│   ├── port/in/       what the module offers: only interfaces
│   │   └── dto/       their commands and results
│   ├── port/out/      what it needs: only interfaces
│   │   └── exception/
│   └── usecase/
├── adapter/
│   ├── in/            web (with dto/ and error/), message listeners, jobs
│   └── out/           persistence (with entity/, mapper/, repository/ …), R2, DeepL, Workers AI
└── config/            wiring
```

Rules ([ADR-0002](adr/0002-modular-monolith.md)):
- A module owns its Postgres schema; no foreign keys cross schemas.
- Only a module's top-level package is its public API; sub-packages are internal.
- Queries go through public APIs, state changes travel as events. Events between modules go through the Modulith event publication registry, a transactional outbox, so they survive crashes.
- Two tests fail the build when a rule is broken: `ModularityTest` (`ApplicationModules.verify()`, module boundaries) and `HexagonalArchitectureTest` (ArchUnit, layers inside each module). The domain may depend only on the JDK and its own domain packages.
- `HexagonalArchitectureTest` also keeps the packages sorted: enums, ports and repositories. `domain/lrc` stays one package on purpose: most of its classes are hidden from the rest of the app.
- `./mvnw verify` also writes module diagrams and canvases (PlantUML, AsciiDoc) to `backend/lyricsync-service/target/spring-modulith-docs`.

## 4. Ingestion

```mermaid
sequenceDiagram
    actor Admin
    participant C as catalog
    participant R2 as R2
    participant MQ as RabbitMQ
    participant N as nlp-service
    participant D as dictionary
    participant DL as DeepL
    participant AI as Workers AI

    Admin->>C: POST /api/admin/songs (audio, .lrc, metadata)
    C->>C: decode → parse → validate
    alt invalid
        C-->>Admin: 422 with every problem
    else valid
        C->>R2: store audio, named by its SHA-256
        C->>C: one transaction: artist + song + lines
        Note over C,R2: if the transaction fails, the audio this upload wrote is deleted again
        C-->>Admin: 201 Created + Location
        opt with a key for the AI
            C->>AI: the whole song, once
            AI-->>C: places that may be misheard
            Note over Admin,C: marks: the song waits as a DRAFT until the admin has decided and continues
        end
        C->>MQ: SongIngested (via outbox), PROCESSING
        MQ->>N: song.ingested
        N->>N: tokenise, lemma, POS, morphology, svp pairs, proven cases
        N->>MQ: song.analyzed
        MQ->>C: tokens, cases
        C->>DL: translate lines without a translation (once)
        Note over C,DL: outside the transaction, saved on their own; without DeepL the song goes on untranslated
        Note over C: the AI is asked about proven cases; without it the song goes on
        C->>D: link tokens (forms → lemma + POS)
        C->>C: READY_FOR_REVIEW or FAILED
    end
```

Audio goes to storage before the database transaction, so no database locks are held during slow I/O. If the process dies between the two steps, an unreferenced file is left behind; that's harmless (nothing points at it), and a later clean-up job can sweep such files. Re-delivering a message replaces the song's tokens, so the pipeline is safe to retry. Messages that keep failing land in a dead-letter queue, and the song shows FAILED with the reason; `POST /api/admin/songs/{id}/analyze` tries again.

The outbox is Spring Modulith's `events.event_publication` table: `SongIngested` is stored in the same transaction as the song and removed once it is sent. If RabbitMQ is down, the upload still succeeds and the message is sent within about two minutes of its return. The backend declares every queue (`IngestionMessagingConfig`):

Every five minutes, `StuckSongsJob` fails the songs that have waited for more than an hour, for example because the database was down when a failure should have been recorded. It also gives up on lyrics checks after ten minutes, for example after a restart. Each message carries the run id of its analysis, so a late answer can't change a newer run.

| Queue | Read by | Holds |
|---|---|---|
| `nlp.song-ingested` | nlp-service | songs to analyse; three crashes on one song dead-letter it |
| `catalog.song-analyzed` | backend | results |
| `catalog.song-failed` | backend | dead letters; marks the song FAILED |
| `ingestion.dead-letters` | nobody | a copy of each dead letter, kept 14 days to look into |

## 5. Review

```mermaid
sequenceDiagram
    actor L as Learner
    participant W as web
    participant B as backend (learning)
    participant CA as catalog API
    participant R2 as R2

    L->>W: open /review
    W->>B: GET /api/reviews/due
    B->>CA: line text + clip times for each chosen sighting
    B-->>W: due saved words with clip info + audioUrl
    W->>R2: range request, play start_ms → end_ms (browser cache first)
    L->>W: Good
    W->>B: POST /api/reviews/{id}/answer
    B->>B: next day it comes back, log the answer
```

## 6. Caching

Rule of thumb: cache what is shared and rarely changes as close to the learner as possible; never cache one learner's data on the server ([ADR-0011](adr/0011-caching-strategy.md)).

```mermaid
flowchart LR
    tq[TanStack Query<br/>memory] --> bc[Browser HTTP cache]
    bc --> cdn[Cloudflare CDN]
    cdn --> traefik[Traefik]
    traefik --> caffeine[Caffeine<br/>in the backend]
    caffeine --> pg[(PostgreSQL)]
    cdn --> r2[(R2 audio)]
```

| Request | First hit that answers it |
|---|---|
| Back to a song in the same session | TanStack Query (no request) |
| The song's MP3 again, any time | Browser cache (immutable, content-hashed URL) |
| Song JSON after a reload | Browser revalidates with `ETag` and gets `304 Not Modified` |
| Song JSON for another learner | Cloudflare CDN, also while the server is down |
| First request after a publish | Caffeine, then PostgreSQL once |
| Due reviews, saved words, the week | Always the backend and database (`private, no-store`) |

Every change to the library is a `LibraryChange` event: `SongPublished`, `SongReanalysed`, `SongUnpublished`, or `MeaningsChanged` after a dictionary import. One class, `LibraryCopies`, reacts to all of them. It clears Caffeine right after the commit. Then, from the outbox, it clears Caffeine again and asks Cloudflare to delete everything tagged `library`, every minute until that works. The order matters: the other way round, Cloudflare could fetch an old copy from us and keep it for a day.

The dictionary import is its own process, so it can't reach the backend's memory. It sends `dictionary.imported` through RabbitMQ, also by way of the outbox.

## 7. Authentication

- identity-service issues a short-lived RS256 access token and a rotating refresh token, both as httpOnly, `SameSite=Lax` cookies on the app's own domain ([ADR-0006](adr/0006-own-identity-service.md)).
- Google login ends in the same two cookies. Google is connected to an existing account only after its password ([ADR-0014](adr/0014-google-login-and-linking.md)).
- A login lasts until 25 days pass without a visit. Using an old refresh token again ends that login, except in the first 30 seconds, because two tabs may renew at the same moment.
- identity-service has its own schema and database user in the same PostgreSQL. Neither service can read the other's tables.
- It creates the queues for `account.created` and `account.deleted` itself: RabbitMQ drops a message that no queue wants, and the backend may start later.
- The backend validates tokens against identity's JWKS endpoint, checks the `ADMIN` role for admin routes, and never sees passwords. It keeps the public keys for a few minutes. If it can't get them, requests that need a login get a 503; songs stay open.
- `AccountCreated` creates the learner. The browser can be faster than that message, so the first request of a new account creates the learner too. `AccountDeleted` removes all learner data ([ADR-0009](adr/0009-account-and-learner.md)). An access token outlives its account by up to 15 minutes, and messages can arrive in the wrong order, so the id stays in `learning.deleted_account` for 30 days: no request and no message creates that learner again.

## 8. Deployment

**v1: Docker Compose on one VPS** ([ADR-0003](adr/0003-compose-first-kubernetes-later.md))

```mermaid
flowchart LR
    gh[GitHub Actions] -->|build, test, push| ghcr[(GHCR)]
    gh -->|ssh: compose pull + up| vps
    edge[Cloudflare edge] -.->|Tunnel, no open web ports| tunnel
    subgraph vps [Hetzner CX33 · Docker Compose]
        tunnel[cloudflared] --> traefik[Traefik] --> backend & identity
        backend & identity --> pg[(Postgres)]
        backend & identity & nlp --> mq{{RabbitMQ}}
        alloy[Grafana Alloy]
        backup[nightly pg_dump]
    end
    ghcr --> vps
    alloy --> grafana[Grafana Cloud]
    gh -->|vinext-cloudflare deploy| workers[Cloudflare Workers · web]
    backup --> r2[(R2)]
```

The setup is in [`deploy/`](../deploy/README.md), apart from the local stack: own project name, volumes, networks and secrets. No container opens a port. Traefik reads its routes from a file instead of Docker labels, because Docker's socket would give it control of the server. The database volume is created by hand, so no Compose command can delete it. CI starts this setup, stops the backend, and restores a backup.

**Stretch: single-node k3s.** Same images; Argo CD syncs Kustomize manifests from the repo, CloudNativePG runs Postgres with backups to R2, cert-manager handles certificates, and Sealed Secrets keeps secrets in git.

## 9. Repository layout

```
/
├── backend/
│   ├── lyricsync-service/   Spring Boot + Modulith: catalog, dictionary, learning, statistics
│   ├── identity-service/    Spring Boot: accounts and login
│   └── nlp-service/         FastAPI + spaCy
├── web/                (Sprint 3)
├── docs/               spec, architecture, ADRs, devlog
├── compose.yaml        local stack (OPS-2.4)
├── deploy/             production stack, backup and restore (OPS-1)
└── GLOSSARY.md
```
