# Deutify

Learn German through music. Lyrics light up line by line as the song plays, every word can be tapped for its meaning, base form and gender, and saved words come back in spaced-repetition reviews that replay the exact line you heard them in.

The code still uses the project's first name, `lyricsync` ([ADR-0017](docs/adr/0017-product-name.md)).

> **Status:** in development. Uploading, word analysis, translations, the synced player and the word card work locally; reliability work and accounts are next. See the [roadmap](docs/PROJECT_SPEC.md#12-roadmap).

## Highlights

- **Synced lyrics** from `.lrc` files, with loop-line and slow-down (pitch preserved)
- **Tap any word**: lemma (`ging → gehen`), word type, der/die/das colour coding, separable verbs (`rufe … an → anrufen`)
- **Reviews with the song's own audio**: words you saved, or words from the songs you finished
- **CEFR levels A1–B2**, guest mode, a daily goal
- **Runs for about €8.50 a month**: one VPS, everything else on free tiers

## Architecture

A Spring Modulith backend (catalog, dictionary and learning modules), a separate identity service, a Python NLP service with spaCy, and a Next.js web app, connected through RabbitMQ. The web app runs on Cloudflare Workers; Traefik routes the API.

```mermaid
flowchart LR
    browser([Browser]) --> edge[Cloudflare]
    edge --> web[web · Next.js on Workers]
    edge -->|/api| traefik[Traefik]
    traefik --> identity[identity-service]
    traefik --> backend[backend · Spring Modulith]
    backend <--> mq{{RabbitMQ}} <--> nlp[nlp-service · spaCy]
    backend & identity --> pg[(PostgreSQL)]
```

More detail:
- [Architecture overview](docs/ARCHITECTURE.md)
- [Project spec](docs/PROJECT_SPEC.md)
- [Reliability plan](docs/RELIABILITY_PLAN.md)
- [How much traffic we can take](docs/TRAFFIC.md)
- [Architecture decision records](docs/adr/)
- [Glossary](GLOSSARY.md)
- [Development log](docs/DEVLOG.md)

## Tech stack

| Area | Tools |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Modulith, Spring Data JPA, Flyway, PostgreSQL |
| NLP | Python, FastAPI, spaCy |
| Web | Next.js, TypeScript, Tailwind, shadcn/ui, TanStack Query |
| Messaging | RabbitMQ |
| Testing | JUnit 5, Testcontainers, ArchUnit, pytest, Vitest, Playwright |
| Ops | Docker, Traefik, GitHub Actions, GHCR, Grafana Cloud; k3s + Argo CD planned |

## Running locally

Requirements: Docker, and JDK 21 if you want to run the backend outside a container.

**Whole stack in containers**

```bash
cp .env.example .env                        # optional: change passwords or ports
docker compose --profile app up -d --build  # Postgres, RabbitMQ, Traefik, backend, nlp-service, identity-service
```

| URL | What |
|---|---|
| http://localhost/swagger-ui.html | API docs (Swagger UI), through Traefik |
| http://localhost:8081/swagger-ui.html | API docs of the login service |

Mails (confirm the address, forgot password) are only written to the log until you put a `RESEND_API_KEY` into `.env`: `docker compose logs identity`.

The Google login is off until `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` are in `.env` (see `.env.example`).
| http://localhost/api/… | Backend API, through Traefik |
| http://localhost:8090 | Traefik dashboard |
| http://localhost:15672 | RabbitMQ management (`lyricsync` / `local_dev_only`) |

Health and metrics (`/actuator/health`, `/actuator/prometheus`) are reachable only inside the Docker network, not through Traefik. `docker compose --profile app down` stops everything; add `-v` to wipe the data volumes.

Everything listens on `127.0.0.1` only, so no other device in your network can reach it.

**An older database** keeps its data. Since REL-2 the backend signs in as a restricted user, `lyricsync_app`, and creates that user itself at the next start. An older backend image can't do that, so once, after updating the code:

```bash
docker compose --profile app pull backend nlp
docker compose --profile app up -d --wait
```

The owner of the tables (`POSTGRES_PASSWORD`) is used only for the database migrations at the start. To change the app's own password, set `APP_DB_PASSWORD` in `.env` and start the stack again.

**Backend from your IDE or terminal**

```bash
cd backend/lyricsync-service
./mvnw spring-boot:run   # starts Postgres and RabbitMQ from ../../compose.yaml, then the app on :8080
./mvnw verify            # unit + Testcontainers integration tests
```

**Fill the dictionary (once)**

Word meanings come from the German Wiktionary extract by kaikki.org: a 95 MB download, saved in a folder git ignores. The import reads it line by line, replaces the imported words in one transaction and then ends; if it fails, the old dictionary stays.

```bash
curl -C - --create-dirs -o backend/lyricsync-service/data/dictionary/german.jsonl.gz https://kaikki.org/dictionary/German/kaikki.org-dictionary-German.jsonl.gz
docker compose --profile app run --rm -l traefik.enable=false -v ./backend/lyricsync-service/data/dictionary:/import:ro backend \
  --app.dictionary.import-file=/import/german.jsonl.gz --spring.main.web-application-type=none
```

kaikki.org plans to remove the per-language files. The import also accepts its extract of the whole Wiktionary (2.9 GB) and keeps only the German words. Running it again is safe: entries keep their ids, and entries added by hand stay as they are.

Did you fill the dictionary before 31 December 2026? Then run the import once more: plurals and verb forms are new, and the word card shows them only afterwards. Songs don't have to be uploaded again.

**Become an admin**

Only an admin can add songs. Once:

1. Sign up in the [Swagger of the login service](http://localhost:8081/swagger-ui.html) with `POST /api/auth/signup`.
2. Give the account the role: `docker compose --profile app run --rm -l traefik.enable=false identity --make-admin=<email> --spring.main.web-application-type=none`

Then log in there with `POST /api/auth/login`. The browser keeps the login for the other Swagger as well, for 15 minutes; `POST /api/auth/refresh` renews it.

**Add a song**

In [Swagger](http://localhost/swagger-ui.html), all under `/api/admin/songs`:

1. `POST /api/admin/songs`: upload the MP3 with its `.lrc` file or text. Set a level (`A1` to `B2`): without one, the song can't be published.
2. `GET /{id}`: wait until the status is `READY_FOR_REVIEW`. If it is `FAILED`, the answer says why, and `POST /{id}/analyze` tries again.
3. `POST /{id}/publish`: the song is in the library. `POST /{id}/unpublish` takes it out.

**Line translations (optional)**

Put a [DeepL API Free](https://www.deepl.com/pro-api) key into `.env` as `DEEPL_API_KEY` and restart the backend. Without a key, songs are analysed but get no English lines; `POST /api/admin/songs/{id}/analyze` adds them later, until the song is published.

**AI check of the lyrics and of Akkusativ and Dativ (optional)**

Put your Cloudflare account id and an API token that may only do "Workers AI" into `.env` as `CLOUDFLARE_ACCOUNT_ID` and `CLOUDFLARE_AI_TOKEN`, and restart the backend. The free plan is enough. With them, a new song waits as a DRAFT while the AI reads its lyrics; if it marks something, decide about it and call `POST /api/admin/songs/{id}/analyze`. Without them, songs are analysed right away.

## Credits

Dictionary data: [Wiktionary](https://www.wiktionary.org/) via [kaikki.org](https://kaikki.org/) (CC BY-SA).
