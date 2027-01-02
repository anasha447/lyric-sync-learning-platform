# lyricsync — Project Spec (v2)

Learn German through music. Working name in code: **lyricsync**; product name and domain to be decided.

Terms in *italics* are defined in [GLOSSARY.md](../GLOSSARY.md). Decisions behind this spec are recorded in [docs/adr](adr/).

---

## 1. What this is

A web platform where **English speakers learn German by listening to songs**.

- *Lines* highlight in time with the audio (from `.lrc` timestamps).
- Looking up a word (press and hold on a phone, click on a PC) opens its meaning, *lemma*, word type and *gender*.
- *Saved words* come back in spaced-repetition *reviews* that replay the song line they were saved from.
- Songs are grouped by *level*: A1, A2, B1, B2.

### Goals, in priority order
1. **Portfolio piece for the German job market**, built to production standards: clean architecture, tests, CI, containers, docs.
2. **A real path to a product.** Free for learners for the first 3 months after launch.
3. **Running cost close to €0**: only the VPS and the domain cost money (section 11).

### Language pair
English (UI and translations) → German. The data model leaves room for more pairs; nothing multi-language is built now.

---

## 2. Status (2026-12-31)

- **Sprint 1 done:** `.lrc` parser, encoding decoder, validator, Flyway baseline, JPA persistence, admin ingestion endpoint.
- **Sprints 1 to 4 are done:** ingestion, the local stack and CI, the synced player, word analysis, dictionary, translations and the word card. Nothing is online yet.
- **Also done:** the Reliability sprint ([plan](RELIABILITY_PLAN.md)) and accounts.
- **Next:** the rest of the backend, then the rest of the pages (section 12).
- `.lrc` files with exact per-line timestamps already exist for the first songs.

---

## 3. MVP features

| # | Feature | Summary |
|---|---------|---------|
| F1 | **Synced lyrics player** | The current *line* highlights and auto-scrolls with the audio. A learner can play from any line (phone: tap the line; PC: ▶, the translation or the line's empty space). |
| F2 | **Word lookup → word card** | *Lemma* (`ging → gehen`), word type, article/*gender*, 1–3 English meanings. Phone: press and hold a word; PC: click it. Opening the card pauses the audio. |
| F3 | **der/die/das colours** | Nouns coloured by *gender*, explained by a legend; the word card and screen readers say the gender in words, so colour is never the only signal. |
| F4 | **Loop line + slow speed** | Loop the current line; speeds 1× / 0.85× / 0.75× with pitch preserved. |
| F5 | **Separable verbs** | In "Ich **rufe** dich **an**", either part highlights its *partner token* and shows **anrufen**. |
| F6 | **Save word** | Saves the *dictionary entry* with a *sighting* (the line it was heard in). Saving the same word from another song adds a sighting. |
| F7 | **Review with song audio** | Cards with the German word and its line; a click turns them. "Easy" or "Hard" decides when a word comes back (section 5.3). Words come from what the learner saved, and from the songs they played. |
| F8 | **Line translation on request** | Per line, or for the whole song. |
| F9 | **Levels and onboarding** | Library tabs A1–B2. A four-step *onboarding* on the first visit asks for a *display name* (optional), the level, *learning reasons* and daily minutes. |
| F10 | **Admin ingestion + review** | Upload audio + `.lrc`, preview the sync, the pipeline analyses the song, the admin fixes *unmatched* tokens and edits translations, then publishes. |
| F11 | **Guest mode** | Play songs, read line translations and make 5 *word lookups* a day without an account (the *guest lookup limit*). Sign-up is asked for when saving a word or past the limit. |
| F12 | **Daily goal + last 7 days** | A day is done with one finished song or three reviewed words. The last seven days are shown; a missed day is only shown as missed (section 5.3). |
| F13 | **Privacy controls** | Self-service account deletion and JSON data export; Impressum and Datenschutzerklärung pages. |

### Out of scope for the MVP
- Word-level alignment (we sync *lines*, not words).
- AI line explanations, "you know X% of this song", automatic level suggestion.
- Payments, native apps, social features, other language pairs.

---

## 4. Levels

- `A1`, `A2`, `B1`, `B2`. The admin sets a song's level; it is required for *publishing*.
- The learner picks a level at onboarding ("I'm a beginner (A1)" … "Upper intermediate (B2)") and can change it in settings. Library tabs can be switched freely.
- A song counts as a *completion* once the learner has played it to the end: at least ten seconds of listening, and the last five seconds are reached, because they are often silent. Each tab shows progress, e.g. `4 / 12 songs completed`.
- After launch: suggest a level from vocabulary difficulty using an openly licensed frequency list; the admin can override.

---

## 5. User flows

### 5.1 First visit (guest) and sign-up
```
Landing → "Start listening" → Onboarding (stored in the browser):
   name (optional) → level → why German (several, optional)
→ Home: "Welcome, Anas" + songs for that level → play songs, look up 5 words a day (no account needed)
→ "Save word", or a lookup past the limit → Sign up (Google, or email + password; name prefilled) or Log in → email verification mail sent (not for Google)
→ onboarding answers + completions are merged into the new learner → the pending save completes
```

### 5.2 Learn with a song (core loop)
```
Library → song card → Song page
  → Play: lines highlight in sync, view auto-scrolls
  → Play from a line: phone tap / PC ▶ → jumps to the line's start and plays (with Loop on, the loop moves there)
  → Look up a word (phone: press and hold; PC: click) → audio pauses → word card
       ├─ "Save word"  → saved (toast "Saved: gehen", or "Saved — added this line")
       ├─ "Hear the line"   → plays the current line once
       └─ close             → audio resumes (unless "stay paused" is on)
  → Loop line / change speed / toggle translation
  → After 10 seconds of playing the song counts for the review
  → Song ends → completion recorded → "Words from this song are ready. Review now?"
```

### 5.3 Review
```
Menu: Review → Word cards 5, Fill the gap 3
  → Front: the German word + the line it was heard in, ▶ plays only this line; Back / Next move without answering
  → Click → the card turns: translation, gender, plural or verb forms, the translated line
  → "Hard" / "Easy" → the card leaves; Undo; "Remove this word"
  → Session summary + today's goal
```
**Which words.** A song gives words once the learner played it for ten seconds; it needn't be finished (ADR-0018).

- When the review is opened, the app picks up to **five new words a day**, mixed from the songs played last. Playing many songs, or one song many times, brings no more than that. "5 more words" brings five more on request. When the played songs have none left, or nothing was played yet, they are **random words** from the published songs, those of the learner's level first. They never come by themselves.
- Every day on which a song is played, it can give up to five words. Words saved from it count first; if the learner saves more, all of them count.
- Picked words are random nouns, verbs and adjectives with a meaning, from the whole song. Helping verbs ("sein", "haben") are left out.
- A saved word has a card at once, also without playing the song on.
- A word is one card, however many songs it comes from. Its lines take turns.
- A removed word comes back only by saving it again. Words of an unpublished song wait until it is published again.

**A session** has up to ten cards, five of them new at most. Words missed last time are always in it, then come the others that wait, then new ones. The order is mixed, another one each time the exercise is opened. Somebody who leaves without an answer also finds other words next time: one in a round of up to three, two in a longer one. Only new words that we picked and that were never answered are exchanged, for others of the same song; saved words stay. A card names only its song ("From Sowieso").

**When.** "Hard": tomorrow, and the word starts again; never twice on one day. A gap solved **after a hint**: after the same break as last time, so the word doesn't move on. "Easy": the word rests for 3, 7, 14 and 30 days; the fifth time in a row it is *learned* and stays away. After its rest

- a **saved** word comes back by itself;
- a **picked** word waits until its song is played again. The app suggests the song: "Play Sowieso again? 4 words are waiting in it."

Days follow the learner's timezone. The answer of the same day can be undone.

**Exercises.** Review has two pages, word cards and *Fill the gap* (section 6.7); the menu opens them. Cards and gaps keep separate progress, and **no word is in both on one day**: of the day's new words three start as cards and two as gaps, a saved word starts as a card, and a word that waits in both takes turns, a day each. Each exercise ends for itself. In the week, a word counts as learned with the first of the two. A word removed from one exercise stays in the other; deleting a saved word from the vocabulary takes it out of both. Cards can show German or English first. After an exercise the app suggests one song of the learner's level that they haven't finished, the most listened first.

**Guests** can't save words. Every day they get two word cards and two gaps, each counted on its own ("1 of 2 free today"); then the page invites them to sign up. The words come from the songs they played: from one song if they played one, mixed from the last ones if they played more. Who hasn't played a song yet gets them from the most listened song, with a button to listen to it. The two cards and the two gaps are different words. The browser picks and counts; the server stores nothing.

**Daily goal.** A day is *done* when the learner finished a song (also one they know already) or reviewed three words. The app shows the last seven days, each done or missed. There is no streak, so a missed day costs nothing.

**Every three days** the learner sees how many words they knew, how many not yet, and how many are learned.

### 5.4 Admin: add a song
```
/admin/songs/new
  → audio (MP3 ≤ 20 MB) + .lrc file or pasted text (≤ 200 KB, lines ≤ 500 characters) + title, artist, level, license + license note
  → sync preview: play the audio with lines highlighting; duration read from the file
  → Submit → PROCESSING   (DRAFT until the analysis pipeline exists, BE-4.4)
  → pipeline (section 7.4): parse → NLP → dictionary linking → line translation
  → READY_FOR_REVIEW (or FAILED with the reason)
  → a warning if words have no meaning, with their list
  → /admin/songs/{id}/tokens: those words highlighted; link them or mark them as names, correct wrong links, choose the meanings that fit the line, edit line translations
  → Publish → PUBLISHED (visible in the library)
```

---

## 6. Frontend (`web/`)

### 6.1 Stack
Next.js API on vinext + TypeScript + Tailwind, shadcn/ui, Vaul (mobile bottom sheet), TanStack Query, Motion (animation), Lucide icons, self-hosted fonts. Vitest + Testing Library; Playwright for one or two end-to-end happy paths. **Mobile first.** Deployed to Cloudflare Workers with vinext ([ADR-0012](adr/0012-web-on-cloudflare-workers.md)).

Look, feel and motion: [DESIGN.md](../DESIGN.md). Users, voice and onboarding: [PRODUCT.md](../PRODUCT.md). Ticket order: [FRONTEND_ROADMAP.md](FRONTEND_ROADMAP.md).

### 6.2 Routes
| Route | Purpose |
|-------|---------|
| `/` | Landing page; leads to `/home` for somebody who is signed in |
| `/signup`, `/login`, `/verify-email`, `/reset-password` | Open the login popup over the page the learner came from, or over Home. Mails and Google lead here |
| `/onboarding` | Four steps: name, level, why German, daily minutes (guest or learner) |
| `/home` | Welcome, continue listening, reviews due, songs for your level, recently added |
| `/songs` | Library with level tabs (`?level=A1`) |
| `/songs/[slug]` | Player + lyrics |
| `/review/cards`, `/review/gaps` | Word cards and Fill the gap; `/review` leads to the cards |
| `/library` also with `?q=`, `?category=` or `?level=` | A search, a category or a level |
| `/vocabulary` | Saved words (search, filter, sort, hear the line, delete) |
| `/settings` | Display name, level, learning reasons, timezone, playback defaults, gender colours, export, delete account |
| `/impressum`, `/datenschutz` | Legal pages |
| `/admin/songs`, `/admin/songs/new`, `/admin/songs/[id]/tokens`, `/admin/learners` | Admin |

### 6.3 Key components
- `LyricsPlayer`: owns the single `<audio>` element; play/pause, seek, loop, speed.
- `LyricLine`: active / past / upcoming states, optional translation row.
- `WordToken`: a `<button>` per token (touch, mouse, keyboard); gender colour; highlights its partner.
- `WordCard`: in the cover's place at ≥ 1024 px, under its line below.
- `PlayerControls` with `PlayButton` (morphing) and `WaveTimeline`, `LevelTabs`, `SongCard`, `Cover` (uploaded or generated), `OptionCard`, `AccountBlock`, `ReviewCard`, `WeekView`.

### 6.4 Player behaviour
- **Sync:** read `audio.currentTime` in `requestAnimationFrame` and find the active line by binary search over start times.
- **Line end:** the next line's start; the last line ends at the song's duration (computed at ingestion).
- **Loop:** when `currentTime >= activeLine.end`, seek to `activeLine.start`.
- **Speed:** `playbackRate` with `preservesPitch = true`.
- **Review clips:** seek to the line start, play, stop at the line end (checked in rAF).
- **Seeking needs HTTP range requests**: R2 supports them; the dev storage adapter must too.
- **No request on tap:** the song response embeds tokens and meanings.
- **Coming back to a song costs nothing:** TanStack Query keeps published songs in memory, and the MP3 comes from the browser cache because its URL never changes (section 7.7).

### 6.5 Gender colours
Three colours that pass WCAG AA on the background. Only nouns are coloured; plurals use their singular's gender. The legend is at the top of the song page; the colours can be turned off in settings.

### 6.6 Guest data
Onboarding answers (display name, level, learning reasons), completions, a pending save, the hints already seen and today's word lookup count live in `localStorage`. On sign-up the web app sends them once to the backend to merge, then clears them. Guests have no server-side data.

### 6.7 Learning features (planned)
Built in this order. Fill the gap and Grammar focus are switched on by the learner and are off by default.

**Key forms on the word card** (LRN-1, built)
- Nouns show the plural (*die Bäume*); verbs show present, past and perfect with *haben* or *sein* (*er geht, er ging, er ist gegangen*).
- The forms come from the Wiktionary import. A missing form is left out, never guessed. An entry corrected by hand wins over the import.
- Several plurals: the first one Wiktionary lists without a remark such as "rare" or "poetic" (*Mann: Männer*, not *Mannen*). Two nouns with one spelling: the plural of the one with more usual meanings (*Ton: Töne*, not the clay's *Tone*).
- Two verbs with one spelling: a tense they don't share is left out (*bewegen: er bewegte* or *er bewog*). That concerns about 110 of 9,000 verbs.
- *es* for what only *es* can do (*es regnet*), *sich* where the verb needs it (*er beeilt sich*), and both helpers where both are right (*er hat / ist gefahren*).

**Fill the gap in Review** (LRN-4, `/review/gaps`)
- The learner hears a line and types the hidden word. A form of *der/die/das* before a noun is hidden too and typed with it; if only the article is wrong, the page says so.
- First mistake: one hint that fits it: the letters that are right, the article, the form, the meaning, or the line once more and slower. Second: the answer is shown next to what was typed, and must be typed; that counts as "Hard". *I don't know* too. The gap stays until it is solved.
- The server remembers which kind of mistake it was (GLOSSARY: Mistake), never what was typed.
- Buttons for *ä ö ü ß* stand below the field. Typing is as forgiving as below.

**Fill the gap while listening** (LRN-2, an option on the song page)
- About every second line misses one word. The learner types it; there are no choices to pick from. The music pauses at the end of the line until they answer or skip. A wrong answer replays the line.
- Typing is forgiving, because many keyboards have no German letters: capitals don't matter, *ä ö ü* can be typed as *a o u* or *ae oe ue*, and *ß* as *s* or *ss*. The right spelling is always shown afterwards.
- For learners with an account, a missed word is offered for review.

**Grammar focus** (LRN-3, after the admin pages)
- The learner picks Akkusativ, Dativ or both. A small "Akk" or "Dat" then stands after each group of words in that case (*durch diese Straßen*). No box, no line and no background; the nouns keep their gender colours. A verb is never marked, because it has no case.
- The reason is in the word card, opened as always (click, or press and hold on a phone). Every word of the group shows the same two short lines: *Akkusativ: durch diese Straßen* and *durch + Akkusativ*. The "Akk" itself isn't a button.
- A word is highlighted only if the word analysis and fixed grammar rules agree (*dem* is never Akkusativ, *mit* always takes Dativ), and the admin has checked it before publishing. When unsure, nothing is shown. An AI gives the admin a second opinion (section 7.10).
- Explanations are one short line each, written once per rule and not generated: *durch + Akkusativ*, *auf dem = Dativ*, *gehören + Dativ*.
- Measured on 229 words whose answers were fixed before the rules were written: 153 found (67 %), none wrong. The rules and their limits are in `backend/nlp-service/README.md`.

---

## 7. Backend

### 7.1 Apps
| App | Tech | Owns |
|-----|------|------|
| `backend` | Spring Boot 4, Spring Modulith, Java 21 | modules **catalog**, **dictionary**, **learning** |
| `identity-service` | Spring Boot 4, Java 21 | accounts, passwords, email verification, password reset, tokens |
| `nlp-service` | Python, FastAPI, spaCy `de_core_news_md` | tokenising, lemma, part of speech, morphology, separable verbs |

Infrastructure: PostgreSQL (one schema per module/service), RabbitMQ, Cloudflare R2, Traefik. Docker Compose for local and v1 production.

### 7.2 Module rules (backend)
- Each module is hexagonal inside: domain (no framework imports) → application (use cases, ports) → adapters.
- Each module owns its schema; no foreign keys across schemas.
- Modules use each other only through a module's public API (queries) or events (state changes). `ApplicationModules.verify()` and ArchUnit tests enforce this.
- Learning reads word and line data live through the dictionary and catalog APIs.

### 7.3 Word lookup at €0
1. **Dictionary import** (one-off job): the German extract from kaikki.org (English Wiktionary data) becomes *dictionary entries* (lemma, part of speech, gender, meanings) and *forms* (inflected spelling → entry).
2. **NLP at ingestion:** nlp-service returns each token's text, character offsets, lemma, part of speech and morphology. For separable verbs it pairs the prefix (`svp` dependency) with its verb, so `rufe … an` gives `anrufen`.
3. **Linking:** first look the surface up in *forms*, then fall back to (lemma, part of speech). Prefer entries with the same part of speech. A split separable verb links to the whole verb on both halves; if the dictionary doesn't have it as one verb (*weht … weg*), each half links on its own. Gender comes from the entry (a diminutive form is neuter: *das Röslein*), with spaCy morphology as a fallback. The entry's lemma replaces spaCy's guess.
4. **Unmatched tokens** (names, slang): marked Unmatched for the admin.
5. **Line translations:** each line goes to DeepL API Free once at ingestion, a repeated line only once per song; admins can edit the result. Before sending, the backend asks DeepL how many characters are used, and stops at 500,000; from 400,000 on it writes a warning to the log. If the lines don't fit, or DeepL can't help, the song is READY_FOR_REVIEW without translations; analysing it again fills in only what is missing.
6. Learners never trigger an external call.

### 7.4 Ingestion pipeline
```
POST /api/admin/songs (multipart)
  → catalog: validate, store audio in R2 under its SHA-256, parse .lrc, save song + lines (PROCESSING)
  → event SongIngested ──(outbox → RabbitMQ song.ingested)──► nlp-service
  → nlp-service analyses lines → song.analyzed (tokens, proven cases)
  → lines are translated, dictionary links the tokens, catalog saves them
  → READY_FOR_REVIEW
```
- Idempotent: re-running a song replaces its tokens and cases. What an admin decided about them stays.
- Each analysis has a run id, which the nlp-service sends back. An answer to an earlier run changes nothing.
- A song without an answer for an hour becomes FAILED and can be analysed again.
- Failures go to a dead-letter queue; the song becomes FAILED with the reason shown to the admin.

### 7.5 API (behind Traefik)
| Method & path | App | Notes |
|---|---|---|
| `POST /api/auth/signup`, `/login`, `/refresh`, `/logout` | identity | Cookies: access token (15 minutes), rotating refresh token (section 7.8) |
| `GET /api/auth/options` | identity | `{"google": true}` if the Google button should be shown |
| `GET /api/auth/google`, `/google/callback` | identity | Google login, opened as pages. Optional `returnTo` (a path on our site) and `keepSignedIn`. Ends at `returnTo`, or at `/login?google=` with `connect` (ask for the password), `cancelled`, `unconfirmed` or `failed` |
| `POST /api/auth/google/link` | identity | Connects Google to the account that already has the address, with its password. Within 10 minutes |
| `POST /api/auth/logout-all` | identity | Signs out every device |
| `POST /api/auth/verify-email`, `/verify-email/again` | identity | Confirm the address; one more mail. Mails via Resend |
| `POST /api/auth/password/forgot`, `/password/reset`, `/password/change` | identity | Forgot password by mail; change it while signed in |
| `GET /api/auth/account` | identity | What it stores about the account, without password and tokens. The backend asks for it with the learner's own token |
| `DELETE /api/auth/account` | identity | `{ password }`, or no body after a Google login in the last 10 minutes; otherwise 403 with `confirmWith`: `PASSWORD`, `GOOGLE`. Deletes the account, its logins and mails, and sends `AccountDeleted` |
| `GET /api/auth/accounts?email=&page=`, `/totals`, `/{id}` | identity | ADMIN; the accounts, newest first, 20 a page, with whether the email is confirmed and `signsInWith`. The backend asks with the admin's own token. The role is read from the database, so a former admin is out at once |
| `GET /api/songs?level=&category=&sort=&page=` | backend | Published songs only, each with `coverUrl` and `categories` (`slug`, `name`); `sort` is `latest` (default), `most-listened`, `most-favourited` or `shortest`; `orders` lists those worth offering now; cacheable (section 7.7) |
| `GET /api/search?q=&level=&page=` | backend | Published songs by title, artist and level, 20 a page; `similar` when nothing was found (section 7.12); cacheable |
| `GET /api/categories` | backend | Categories with at least three published songs: `slug`, `name`, `songs` (how many); cacheable |
| `GET /api/categories/{slug}?page=` | backend | One category with a page of its songs, the newest first; also with a single song |
| `GET`, `POST /api/admin/categories`, `PUT`, `DELETE /api/admin/categories/{id}` | backend | Every category with its numbers; create, rename, delete. 409 when the name is taken |
| `GET`, `PUT /api/admin/songs/{id}/categories` | backend | The categories of a song; `PUT` with `categoryIds` replaces them, three at most |
| `GET /api/songs/{slug}` | backend | Song + `categories` (`slug`, `name`) + lines + tokens with meanings embedded + confirmed cases (`start`, `end`, `wordCase`, `explanation`), plus `audioUrl` and `coverUrl` (public CDN URLs; `coverUrl` empty when the song uses generated artwork); `ETag` from the song version and the content |
| `GET`, `PATCH /api/me/learner` | backend | Display name, level, learning reasons, timezone, settings (`playbackSpeed`, `genderColours`), `hintsSeen`; a missing field stays as it is |
| `POST /api/me/guest-import` | backend | Same fields plus `completedSongs` (song ids) and `startedSongs` (song id, place, when; the newest ten). Works once; fills only what the learner hasn't chosen yet |
| `GET /api/favourites?page=` | backend | The learner's favourite songs, newest first, 20 a page, with the same fields as the library's list. A song that is offline is left out until it returns |
| `GET /api/favourites/ids` | backend | The ids of all favourites, so every heart on the site knows its state |
| `GET /api/continue-listening` | backend | The songs the learner started but didn't complete, the last played first, each with `positionMs` and the same fields as the library's list |
| `PUT /api/continue-listening/{songId}` | backend | `{"positionMs": 42000}`: the learner plays this song and is here now, 204. The player sends it first after ten seconds of playing, which also makes the song count for the review. Nothing changes for a completed song or one removed less than 24 hours ago |
| `DELETE /api/continue-listening/{songId}` | backend | Removes it, 204. `DELETE …/{songId}/removal` is "Undo" |
| `PUT`, `DELETE /api/favourites/{songId}` | backend | Adds or removes a song, 204, also the second time. 404 for adding a song outside the library |
| `GET /api/me/export` | backend | Everything we store about the learner as one JSON file: account, settings, finished songs, saved words, reviews, favourites. 503 if the identity-service doesn't answer: never half a file |
| `POST /api/vocab` | backend | `{ tokenId }`: the server derives entry, song and line. `outcome` is `SAVED` (201), `LINE_ADDED` or `ALREADY_SAVED` (200). 404 for a word outside the library, 422 for one without a dictionary entry |
| `GET /api/vocab?q=&kind=&sort=&page=`, `DELETE /api/vocab/{id}` | backend | The saved words, 20 a page, with gender, meanings, plural or verb forms, number of sightings and `heardIn`: the newest line that learners can still see, with its audio, times and the place of the word, or `null`. `q` finds German and English, also without umlauts ("tur" and "tuer" find "Tür"); `kind` is `der`, `die`, `das`, `verb` or `other`; `sort` is `newest`, `oldest` or `most-heard` |
| `GET /api/reviews/due?exercise=cards&limit=10` | backend | Picks today's new words first. `due` (how many wait today), `more` (whether the played songs have more words), `begun` (`false` until the learner has had a first word) and `cards`, five new ones at most: the word with its details, `saved`, `daysIfKnown`, and one line with text, translation, `audioUrl`, `startMs`, `endMs` and where the word stands in it, with the article that belongs to a noun. `exercise` is `cards` (the default) or `gaps`, here and below |
| `POST`, `DELETE /api/reviews/{id}/answer?exercise=cards` | backend | `{ recall, mistake }`: `recall` is `KNOWN`, `HELPED` or `MISSED`; `mistake` is `SPELLING`, `ARTICLE`, `FORM`, `MEANING`, `OTHER` or nothing. Answers with `dueOn` and `learned`; twice counts once. `DELETE` takes back today's answer |
| `POST /api/reviews/more?exercise=cards` | backend | Five more new words, from the played songs or else random ones; answers like `due` |
| `POST /api/reviews/again?exercise=cards` | backend | Like `due`, for an exercise that was left without an answer: one or two words that were never answered are other ones of the same song |
| `GET /api/reviews/count` | backend | `{ cards, gaps }`: how many words wait today, for the menu. Picks nothing |
| `GET /api/reviews/songs` | backend | `again`: the song in which most rested words wait, with `words`, or `null`; `next`: a song to listen to, with `finished`, or `null` |
| `DELETE /api/reviews/{id}?exercise=cards` | backend | The word stops coming back in this exercise; a saved word stays in the vocabulary |
| `GET /api/progress` | backend | `levels`: completed and published songs of A1 to B2, and `completedSongs` (ids). Only songs that are published now; never part of the cached song answers |
| `POST /api/searches` | backend | Guests too: `{ text }`, 1 to 80 characters; counts one search, always 204 |
| `POST /api/listens` | backend | Guests too: `{ songId, listened, finished, lookups: [{ tokenId, times }], replays: [{ lineId, times }] }`, one message per listen. Words and lines of other songs are left out |
| `POST /api/progress/songs/{id}/complete` | backend | `id` from `GET /api/songs`. Counts once for the progress; how often it was finished is counted too |
| `GET /api/me/week` | backend | `today` (`done`, `songFinished`, `reviewedWords`, `wordsNeeded`), `days` (seven, each `DONE`, `MISSED`, `OPEN` or `NOT_YET_HERE`), `learned`, and `summary` of the newest three finished days or `null` |
| `GET /api/admin/learners?email=&page=` | backend | ADMIN; everybody with an account, newest first, 20 a page: email, display name, level, join date. `email` finds a part of the address |
| `GET /api/admin/learners/{id}` | backend | ADMIN; one learner: account, level, reasons, last active day, how many saved words and favourites, and the finished songs with how many times |
| `GET /api/admin/learners/totals` | backend | ADMIN; how many there are, how many are new this month, and how many chose each level and reason |
| `POST /api/admin/songs` | backend | ADMIN |
| `GET /api/admin/songs?page=` | backend | ADMIN; every song, newest first, with status, failure reason, level, the number of unmatched words, the state of the lyrics check and the number of open marks |
| `GET /api/admin/songs/{id}` | backend | ADMIN; status, and the reason when FAILED; `wordsWithoutMeaning`, to warn the admin after an upload; lines with their ids and translations |
| `PATCH /api/admin/songs/{id}` | backend | ADMIN; title, artist, level, license and note; a missing field stays. The slug never changes |
| `PUT /api/admin/songs/{id}/lyrics` | backend | ADMIN; a new `.lrc` file or text for a DRAFT, FAILED or READY_FOR_REVIEW song, which is then analysed again, 202. A line whose text stays keeps its translation |
| `PATCH /api/admin/songs/{id}/lines/{lineId}` | backend | ADMIN; the line's translation. Kept when the song is analysed again |
| `PUT`, `DELETE /api/admin/songs/{id}/cover` | backend | ADMIN; JPEG, PNG or WebP up to 2 MB, with an optional note |
| `POST /api/admin/songs/{id}/analyze` | backend | ADMIN; analyses a DRAFT, FAILED or READY_FOR_REVIEW song (again), 202. Corrections accepted in the lyrics check are put into the lyrics first |
| `GET /api/admin/songs/{id}/lyrics-check` | backend | ADMIN; `state` (`WAITING`, `RUNNING`, `DONE`, `UNAVAILABLE` or empty: never checked), `open`, and the marks with their lines and times, suggestions, reason and decision |
| `POST /api/admin/songs/{id}/lyrics-check` | backend | ADMIN; checks the lyrics (again), 202. 409 without a key |
| `PUT /api/admin/lyrics-marks/{id}/decision` | backend | ADMIN; `{ decision, correction, wholeLine }`: `ACCEPTED` with the words that are really sung, or with the whole line, or `IGNORED`. `DELETE` opens the mark again |
| `GET /api/admin/songs/{id}/tokens?status=` | backend | ADMIN; every word of the song by line, with status, entry and shown meanings. `UNMATCHED` words need a decision |
| `GET /api/admin/dictionary?word=` | backend | ADMIN; the entries a spelling can belong to, with all their meanings |
| `GET /api/admin/statistics/songs?sort=` | backend | ADMIN; listens today, in the last 30 days and in total, and how many of 100 reached the end. `TODAY`, `LAST_30_DAYS`, `TOTAL`, `FULL_SHARE` or `TITLE` |
| `GET /api/admin/statistics/words?period=` | backend | ADMIN; the 20 most looked-up words, and the 20 that still have no meaning, with their songs. `TODAY`, `LAST_30_DAYS` or `TOTAL` |
| `GET /api/admin/statistics/searches?period=` | backend | ADMIN; the 20 most frequent search texts, and the 20 most frequent that find nothing now, each with how often and how many songs it finds |
| `GET /api/admin/statistics/songs/{id}/lines?period=` | backend | ADMIN; the 20 most replayed lines of a song, with text and translation |
| `PATCH /api/admin/tokens/{id}` | backend | ADMIN; `{ entryId, meanings, wholeSong }`, or `withoutEntry` for a name or a sound. Up to three meanings of the entry, in the order to show; they belong to the word in this line. Kept when the song is analysed again |
| `GET /api/admin/songs/{id}/cases` | backend | ADMIN; proven Akkusativ and Dativ by line, with the rule, the reason, the AI's `secondOpinion` (`AKKUSATIV`, `DATIV`, `OTHER`, `UNSURE` or empty: no answer) and the decision; `open` counts those without one |
| `PUT /api/admin/cases/{id}/decision` | backend | ADMIN; `{ decision }`: `AKKUSATIV`, `DATIV` or `NONE` (show nothing). Kept when the song is analysed again |
| `POST /api/admin/songs/{id}/cases/confirm` | backend | ADMIN; confirms all open ones where the AI agrees with the rule. With `?unchecked=true` also those without an answer from the AI, never those where it disagrees |
| `POST /api/admin/songs/{id}/publish`, `/unpublish` | backend | ADMIN; publishing needs a level and no unmatched words |

The backend closes every address that isn't opened on purpose: songs are public, `/api/me`, `/api/progress`, `/api/vocab`, `/api/reviews`, `/api/favourites` and `/api/continue-listening` need a login, `/api/admin` needs the ADMIN role. Without a login the answer is 401, without the right 403. A request that changes something must come from our own site (`Origin`), otherwise 403.

Errors are `application/problem+json` (RFC 9457) with the same shape everywhere: 400 for missing or malformed fields, 413 for uploads over 20 MB, 422 when the content breaks a rule (for example a bad `.lrc` line), 500 for anything unexpected, which is logged and never exposes internals. Where it helps, `errors` lists each problem as `{ "field" | "line", "message" }`.

Example token in `GET /api/songs/{slug}`:
```json
{
  "id": "5b0c…", "index": 2, "text": "ging", "start": 7, "end": 11, "lemma": "gehen",
  "pos": "VERB", "gender": null,
  "separableLemma": null, "partnerTokenId": null,
  "meanings": ["to go", "to walk"],
  "plural": null, "present": "er geht", "past": "er ging", "perfect": "er ist gegangen"
}
```
- `start` and `end` are the word's place in the line's text, so punctuation stays where it is.
- `pos` is the dictionary entry's word type (`NOUN`, `VERB`, `PREPOSITION`, …). For an unmatched token it is `null` and `meanings` is empty.
- `gender` is `MASCULINE`, `FEMININE` or `NEUTER`, and only nouns have one.
- At most three meanings. The one found in the line's English translation comes first, the others keep the dictionary's order. The comparison is by words, so a free translation can hide the right one; then the order stays. What an admin chose always wins.
- Notes in brackets longer than 30 characters are left out, unless the meaning would be empty or look like another one. The admin sees them in full.
- Both are decided when the song is read, so published songs, corrected translations and a new dictionary need no new analysis.
- `plural` is for nouns, the tenses are for verbs. An unknown form is `null`.

### 7.6 Events
| Event | From → to | Carries |
|---|---|---|
| `SongIngested` | catalog → nlp-service (RabbitMQ) | song id, run id, lines |
| `song.analyzed` | nlp-service → catalog (RabbitMQ) | song id, run id, tokens per line |
| `AccountCreated` | identity → learning (RabbitMQ) | account id, email verified flag |
| `AccountDeleted` | identity → learning (RabbitMQ) | account id. The other modules store nothing about a person |
| `DictionaryImported` | dictionary import → backend (RabbitMQ) | number of entries and forms |
| `SongPublished`, `SongReanalysed`, `SongUnpublished`, `SongCorrected`, `MeaningsChanged`, `SongCompleted` | inside the backend (Modulith) | ids; all but the last clear the cached song responses, ours and Cloudflare's |

### 7.7 Caching
Details and reasons: [ADR-0011](adr/0011-caching-strategy.md).

| What | Where it's cached | Until |
|---|---|---|
| Audio | Browser + Cloudflare CDN: public URL `audio/<sha256>.mp3`, `Cache-Control: public, max-age=31536000, immutable` | Forever (a new upload is a new URL) |
| Published song JSON, library pages, search answers (not in Caffeine) | Browser (TanStack Query, `ETag` revalidation), Cloudflare (1 day, and up to 7 days old while the server is down), backend Caffeine | The song is republished, re-analysed or unpublished, or the dictionary is imported again |
| Frequent dictionary forms (ingestion) | Backend Caffeine | Size limit |
| Learner data (reviews, saved words, the week, settings) | Browser memory only; server sends `Cache-Control: private, no-store` | Every change the learner makes |

Browsers get `max-age=60, stale-while-revalidate=600`; Cloudflare gets its own, longer time and deletes its copy when we tell it to.

No Redis while there's a single backend instance; no Hibernate second-level cache. Cache hit ratios are exported as Prometheus metrics.

### 7.8 Accounts and staying signed in
Details and reasons: [ADR-0006](adr/0006-own-identity-service.md), [ADR-0014](adr/0014-google-login-and-linking.md).

- **Two ways in:** Google, or email and password. One email address is one account.
- **Staying signed in:** each visit starts a new 25-day period. After 25 days without a visit the learner signs in again. The box "Keep me signed in" is ticked by default; without it, the login ends when the browser closes, and on the server after a day without a visit.
- **Refresh tokens work once.** Using an old one again ends that login on that device, except in the first 30 seconds: two open tabs may renew at the same moment.
- **Password rule:** at least 6 letters and 2 numbers, and at most 72 bytes, which is BCrypt's limit. Very common passwords are refused, also with numbers around them (*password12*), and so is the name from the email address (*anna* for anna@…). The message says exactly what is missing, for example "Add 1 more number".
- **Wrong email or password** gives one message for both. Sign-up does say when an email already has an account: a new learner is signed in at once, so the difference would show anyway. A limit per visitor (30 at once, then 10 a minute) keeps strangers from testing many addresses.
- **Email confirmation:** one mail with one button; the link works for 3 days. The app works before that, with a small reminder.
- **Forgot password:** a link by email that works once, for one hour; a new password signs out every device and signs in here, so waiting after wrong passwords ends too. The answer never tells whether the address has an account. A signed-in learner can change the password in the settings by entering the old one.
- **Signing out:** on this device, or on all devices. Other devices can stay signed in for up to 15 minutes, until their access token ends.
- **Limits:** wrong passwords are counted per email address in PostgreSQL, so a restart doesn't reset them; also for an address without an account, or the wait would tell. After three tries the wait is 5 seconds, then doubles up to a minute. The account is never locked, and "Forgot password" always works. An address gets at most 3 mails an hour, and a warning is logged at 80 mails a day. A mail that can't be sent waits in the outbox and is tried again for an hour.
- **Requests from other websites (CSRF):** a request that changes something is refused unless its `Origin` is ours. `SameSite=Lax` alone isn't enough.
- **Signing keys:** two can be valid at once, so a key can be replaced without signing anyone out.
- **Admin:** a normal account gets the ADMIN role through a command on the server. No endpoint can give it.

### 7.9 Statistics
Counting (STAT-1) and the numbers for the admin (STAT-2) are built. The player reports with FE-6.6, the page is FE-6.7.

The admin sees which songs work and which words and lines are hard. These statistics count songs, words and lines, never what one person does. The only exception is apart from them: how often a signed-in learner finished a song (section 7.11).

| Number | Counted when |
|---|---|
| **Listens** per song | 30 seconds were played, or half of a song shorter than a minute; jumping ahead doesn't count as playing |
| **Full listens** per song | A listen reaches the end |
| **Word lookups** per word and song | A word card opens; words without a meaning are counted too, so the admin can fix them |
| **Line replays** per line | A learner plays a line again, by tapping it, with the loop or with "Hear the line" |

- **The browser reports them,** because most song requests are answered by a cache and never reach the backend. It collects the numbers of one listen and sends them in one small message.
- **Stored as totals per day** of the calendar in Berlin. No account, no guest id, no IP address and no exact time. So the numbers are listens, not people.
- **Never exact.** Anyone can send such a message, so each message has upper limits (one listen, 100 words and 100 lines, each at most 20 times), and its address has a rate limit of its own. No decision about a person or money may depend on these numbers.
- **The player never waits for it.** If a message is lost, the learner doesn't notice.
- **Only the admin** can read them, on a page of the admin area: today, the last 30 days and the total.
- A word without a meaning leaves the list when an admin has linked it or marked it as a name. A song that is offline stays in the list if it was listened to.
- Not used: Google Analytics or any other outside service.

### 7.10 Checking lyrics and cases with an AI
A language model on Cloudflare Workers AI reads every new song. It only suggests; the admin decides. Lyrics are BE-6.7, cases are part of BE-6.5. Both are built ([ADR-0016](adr/0016-ai-second-opinion.md)); the page for the lyrics comes with FE-6.2.

| Step | Who | What |
|---|---|---|
| 1. Upload, check of file and times | backend | as today |
| 2. Check of the lyrics | AI | marks places that may be misheard, each with up to three suggestions and a reason. The song stays a DRAFT meanwhile |
| 3. Decision | admin | listens to each marked line, then takes one suggestion, types the right words, or ignores it; one decision per mark. Then "Continue" once for the whole song. Without marks the song continues by itself |
| 4. Analysis, dictionary, translation | nlp-service, backend, DeepL | as today, but only now, so a corrected line is translated once |
| 5. Grammar rules | nlp-service | prove Akkusativ or Dativ; it has the sentence tree they need (built) |
| 6. Second opinion on the cases | AI | only about what the rules proved, and it doesn't see our answer (built) |
| 7. Review and publishing | admin | words without a meaning, translations, cases |

- **Two questions, not one,** because a wrong word also leads to a wrong case.
- **Our rule decides.** The AI agrees: ready to confirm. It disagrees or is unsure: the admin sees both answers. No rule: learners see nothing.
- **Every answer is checked:** the line and the word must be in the song, and the form must be complete.
- **An upload never fails because of it.** Without a key, the song is analysed right away. At the free limit or when the service is down, it waits as a DRAFT, and the admin repeats the check or continues without it.
- **A mark belongs to a text:** a correction changes every line with exactly this text. An ignored mark isn't shown again.
- Words without a meaning still block publishing. Open suggestions about lyrics only warn.
- Once per song, or when the admin asks again. Learners never cause a call (ADR-0010).

**First test of the cases** (2026-12-31, `@cf/google/gemma-4-26b-a4b-it`, the 119 lines of `backend/nlp-service/tests/cases.txt`, answers not sent):
- 221 of the 229 words in Akkusativ or Dativ right (97 %). It agreed with all 97 groups our rules had proven, and was right for 68 of the 76 words they say nothing about.
- Two words got the wrong one of the two cases (*zwischen Himmel und Erde*); for the other six it said Nominativ.
- Without "thinking": 4 to 7 seconds and about 26 neurons per 30 lines. With it: no answer within 12,000 tokens, at 335 neurons.

**Second test, difficult lines** (same day and model, 91 words in 86 of our own lines, mostly without commas):
- 81 right, 9 wrong, once "not sure". With one more sentence in the question (a line can hold two sentences, a person spoken to is Nominativ) 82 were right and 8 wrong.
- It noticed the one wrong case our rules still give (*Ich wache auf die Vögel singen*). Of 14 wrong cases that an earlier, looser version of the rules gave in these lines, it noticed 12.
- Its own mistakes are nearly all persons spoken to (*Ich brauche dich, Baby*): 7 of the 8.
- So it is worth having as a second opinion, and it can't replace the rules or the admin. The numbers are small.

**First test of the lyrics** (2026-12-31, same model, one song of 79 different lines written down by listening; the answers are the owner's corrected version, listed before asking):
- It marked 9 of the 11 lines with a known mistake. Missed: *dein* for *deinen*, and *auf meiner* for *auf meine*, which is debatable.
- It marked 4 more lines. Two are probably real mistakes that the corrected version still has; two are false alarms.
- **Its suggestions are much weaker than its marks:** 3 of the 9 were the right words (*bleib*, *kenn*, *geh*). Others fit the line but aren't what is sung (*gehen* for *ziehen*).
- In the corrected version it marked 6 lines: the same two probable mistakes and 4 false alarms. So nearly every song will have marks.
- It says "sure" about almost everything, right or wrong, so that value is useless.
- 5 to 24 seconds and 18 to 28 neurons per song.
- **A stricter question is better:** it says that a program misheard the words, forbids synonyms with an example, and asks for up to 3 suggestions; the answer's form is fixed by a JSON schema. It marked the same 9 lines, with the right words for 4 instead of 3, and 3 instead of 4 false alarms in the corrected version. Without the schema, a similar question broke the form and changed its mind in between.
- It still suggests some words that only fit the meaning (*wird* for *färbt*). Dropping what doesn't sound similar would also drop right answers (*doch* for *auf*), so the admin decides.
- **Other models, same song and question** (Workers Free): `gpt-oss-120b` marked the same 9 lines with 4 right words (*färbt*, *vergess' ich*, *bleib*, *geh*), but 6 false alarms, 62 seconds and 232 neurons. `qwen3.8-27b` marked 8, with 1 right word, 2 false alarms and 229 neurons. `mistral-small-3.1-24b` broke the answer's form. Gemma 4: 9 lines, 4 right words, 2 false alarms, 31 neurons. So we stay with Gemma 4. `glm-5.3`, `deepseek-v4.1-flash` and `inkling-2-small` need the paid plan and weren't tested.
- One song only, and the questions were improved on that same song, so the numbers are a rough guide.

### 7.11 The admin's list of learners
Built (BE-6.8); the page is FE-6.8. The admin sees who learns here: a list, and the details of one learner after a click. Only for looking.

- **Two services know half each:** the identity-service the email, the backend the name, level and progress. The backend asks for a whole page of accounts, then reads the names of all of them in one query.
- **No N+1:** the list costs one question to the identity-service and one query, for 1 learner as for 20. A test compares the queries.
- **Search by email only.** Searching by name would need the names in the identity-service or the emails in the backend.
- **How many times** a song was finished is counted since BE-6.8. Songs that were stopped halfway aren't shown.
- **Never shown:** passwords, Google's id, single review answers.
- The number of times is in the learner's own export and is deleted with the account.

### 7.12 Finding songs
Search (BE-7.1), categories (BE-7.2), and sorting and filters (BE-7.3) are built. Home and the library have search and categories (FE-5.17). The rest is planned.

**Search** (`GET /api/search?q=`)
- Finds published songs by title, artist and level, also together: "A2 sommer". A level typed into the text wins over the chosen one.
- Every word must appear, in the title or the artist. Titles that start with the text come first.
- Capitals and accents don't matter; "fur", "fuer" and "für" are the same.
- Nothing found: up to six songs of any level that are written almost like the text, for "Did you mean". PostgreSQL's `pg_trgm` compares them, so there is no search server.
- The page asks after Enter, not after every letter. An empty search field shows the newest songs and the categories. What others search for is never shown to visitors.

**Categories** (BE-7.2)
- For example "Before sleep" or "On the way". The admin creates and renames them, and gives a song up to three.
- Home, Library and search list a category only from three published songs on.
- A song's own page always shows its categories, and a click opens one even with a single song.
- The address of a category stays when its name changes, so links keep working. Deleting a category keeps its songs.

**Sorting and filters** (BE-7.3), for the library and for the rows on Home
- Sort by Latest (the default), Most listened (the last 30 days), Most favourited or Shortest first. The admin's song list can also be sorted by title; learners don't get that.
- Filter by level, by category and by "Not completed", which shows the songs under Continue listening and nothing else. Filters and sorting can be combined.
- Home has no filter menu. It shows rows such as "New songs" and "Short songs"; "See all" opens the library with that choice.
- Most listened and Most favourited are offered when at least three songs have three listens or favourites each. Until the player reports listens (FE-6.6), Most listened stays hidden.
- Both can be up to a day old, because Cloudflare keeps the answers that long. The newest songs show at once, because publishing clears the copies.
- The catalog only sorts. The modules that count hand it a number per song (`SongScores`), so the catalog doesn't depend on them.
- A song that was offline doesn't become new again: the day it was first published is kept.

**Continue listening** (BE-7.5), the first thing on Home
- Songs a person started but didn't finish, the last played first. Each goes on where they stopped. A finished song leaves the list.
- Ten songs at most. When an eleventh is started, the one played longest ago is deleted, not only hidden.
- The library's filter "Not completed" shows this same list. A song that was never opened isn't in it. With ten songs, the browser can filter by level and category itself.
- Everybody has their own list: a learner's is stored with the account and is the same on every device, a guest's stays in the browser and moves to the account at sign-up.
- A song that was pushed out may come back at once; only a removed one has to wait.
- A song can be removed, with "Undo" for a few seconds. It comes back only when the person plays it again 24 hours later or more. Library and search always have it.
- This stores songs that were stopped halfway for a person, which we didn't do before. The admin doesn't see them. They are in the export and are deleted with the account.

**What people search for** (STAT-3)
- The admin sees each text with how often it was searched and how many songs it found, for today, 30 days and in total. Searches that found nothing show which songs are missing.
- The songs are counted when the admin looks, so a song that was added since then isn't missing any more.
- The page reports a search once, when the person has stopped typing or opens a result (`POST /api/searches`). Counting in `GET /api/search` would be wrong: Cloudflare answers many searches, and the page already asks while somebody types.
- Like all statistics: totals per day, never who searched. Unlike them, deleted after 12 months, because people can type anything. Text that looks like an email address or a phone number isn't saved. A name can't be recognised, so the privacy page must say that search texts are counted.
- At most 5,000 different texts a day, so nobody can fill the disk.

**Pages for saved words and favourites** (BE-7.4): 20 at a time, like the library. The hearts can't use a page, because a song on the screen may be an old favourite. They get a short list with all ids.

---

## 8. Data model

**catalog**
- `language` (code, name)
- `artist` (id, name — unique, case-insensitive)
- `song` (id, slug — unique, title, artist_id, language_code, cefr_level, duration_ms, status, version — bumped on every update, failure_reason — only when FAILED, license_type, license_note, audio_key (`audio/<sha256>.mp3`), cover_key (`cover/<sha256>.<ext>`, optional), cover_note (optional), sync_granularity, created_at, published_at, first_published_at — for "Latest" — only when PUBLISHED)
- `category` (id, slug — unique, stays when the name changes, name — unique, case-insensitive, created_at)
- `song_category` (song_id, category_id)
- `song_line` (id, song_id, line_index, raw_text, start_ms, end_ms > start_ms, is_instrumental, contextual_translation, cultural_note)
- Every rule the domain enforces is also a database constraint, so a bug or a manual SQL fix can't store a song the code would refuse.
- `token` (id, line_id, token_index, surface, lemma, part_of_speech, morph (jsonb; holds this occurrence's gender), char_start, char_end, separable_lemma, partner_token_id, dictionary_entry_id, match_status)
- `case_group` (id, line_id, char_start, char_end, surface, word_case, rule, decided_by, second_opinion): words in a proven case, written again with every analysis
- `case_decision` (line_id, char_start, surface, decision): what the admin decided. Learners see only groups with one that isn't NONE
- `lyrics_check` (song_id, id, state, started_at): the newest AI check of a song's lyrics
- `lyrics_mark` (id, song_id, line_text, char_start, wrong, suggestions, reason, decision, correction, whole_line): places to listen to. Accepted ones are removed when they are put into the lyrics

**dictionary**
- `dictionary_entry` (id, lemma, pos, gender, meanings, plural, present_tense, past_tense, perfect_tense, source = wiktionary | manual | deepl)
- `dictionary_form` (form, entry_id, tags)

**learning**
- `learner` (account_id, display_name (optional, ≤ 30), cefr_level (empty until chosen), learning_reasons (set of MOVING, WORK, STUDIES, CULTURE), timezone, playback_speed, gender_colours, hints_seen (set, e.g. `press-and-hold`), created_at, guest_imported_at)
- `favourite` (learner_id, song_id, added_at)
- `saved_word` (id, learner_id, dictionary_entry_id, created_at) — unique (learner_id, dictionary_entry_id)
- `sighting` (saved_word_id, line_id, song_id, created_at) — one per word and line. No token: a new analysis gives tokens new ids, and the words to highlight are the tokens of the line with the same entry
- `review_card` (id, learner_id, dictionary_entry_id, song_id and line_id (only for picked words), turn (in which exercise it comes on which day), created_at) — unique (learner_id, dictionary_entry_id)
- `review_progress` (card_id, exercise = CARD | GAP, known_in_a_row, due_on (empty = learned), removed_at)
- `review_log` (card_id, exercise, day, known, helped, mistake, known_before, due_before, reviewed_at) — one answer per card, exercise and day
- `song_completion` (learner_id, song_id, completed_at, times)
- `started_song` (learner_id, song_id, position_ms, played_at, removed_at)
- `played_song` (learner_id, song_id, played_on, played_at, words_left): which songs give words for the review
- `song_day` (learner_id, day): a day on which the learner finished a song

**statistics** (totals, nothing about a person)
- `song_listens` (day, song_id, listens, full_listens)
- `searches` (day, text, times)
- `word_lookups` (day, song_id, entry_id (empty: no meaning), word, times)
- `line_replays` (day, song_id, line_id, times)

**identity**
- `account` (id, email, password_hash (empty for Google-only accounts), google_id (Google's permanent id, unique, optional), role, email_verified_at, created_at)
- `refresh_token` (token_hash, login_id, created_at, replaced_at)
- `external_login` (account_id, provider = google, subject, created_at) — unique (provider, subject)
- `login` (id, account_id, keep_signed_in, created_at, expires_at): one sign-in in one browser
- `login_attempt` (email_hash, tries, next_try_at)
- `email_token` (id, account_id, purpose = confirm email | reset password, token_hash, created_at, expires_at, used_at)

---

## 9. Quality bar
- **Architecture:** hexagonal modules; framework-free domain; Modulith + ArchUnit boundary tests.
- **Tests:** JUnit 5 + Testcontainers (Postgres, RabbitMQ); pytest; Vitest + Playwright.
- **CI:** GitHub Actions builds and tests every PR; images for `main` go to GHCR with a vulnerability scan.
- **API docs:** OpenAPI (springdoc) per Spring app.
- **Observability:** Actuator health, Prometheus metrics and JSON logs, shipped to Grafana Cloud's free tier.
- **Performance:** layered caching from the browser to the backend (section 7.7); returning to a song downloads nothing.
- **Accessibility:** keyboard-navigable player and tokens, visible focus, WCAG AA contrast, never colour alone.
- **Security:** BCrypt, httpOnly cookies, ADMIN checked in the service (and routed only via Traefik), input validation, upload size and type limits, rate limits in three layers: Cloudflare, Traefik per visitor, the app per account.
- **Reliability:** time limits on every outside call, circuit breakers for DeepL, R2 and Workers AI, one server with no open web ports ([plan](RELIABILITY_PLAN.md), [ADR-0013](adr/0013-cloudflare-tunnel.md)).
- **Privacy:** only essential cookies; no tracking of people, only totals per song, word and line (section 7.9) and how often a signed-in learner finished a song; the admin can see the list of learners, which the privacy page must say (section 7.11); account deletion and export. After a deletion the backend remembers only the account's id for 30 days, so that a login token that is still valid can't bring the learner back. Encrypted backups keep deleted data for up to 14 days.
- **README:** architecture diagram, one-command local run, live demo link, demo GIF.

---

## 10. Content and licensing
- Publish only songs whose license allows translation and commercial use: public domain or CC0, CC BY, CC BY-SA, own recordings, or written permission. NonCommercial and NoDerivatives are rejected.
- Every song stores its license and a note (source URL, attribution, permission).
- Seed content: German folk songs with public-domain lyrics and openly licensed recordings (for example from Wikimedia Commons), at least 3 per level.
- Footer credit: "Dictionary data: Wiktionary (CC BY-SA)".

---

## 11. Cost plan (first 3 months)

| Item | Choice | Cost |
|------|--------|------|
| Word meanings | Wiktionary data (kaikki.org) in Postgres | €0 |
| Line translations | DeepL's free API plan, once per line. Our account has 1,000,000 characters **in total**, not per month; the backend stops at 500,000 | €0 until then |
| NLP | spaCy, self-hosted | €0 |
| Audio | Cloudflare R2 free tier (10 GB, no egress fees) | €0 |
| CDN | Cloudflare (comes with the domain) caches audio and public API responses | €0 |
| Email | Resend free tier | €0 |
| Monitoring | Grafana Cloud free tier | €0 |
| CI + images | GitHub Actions + GHCR (public repo) | €0 |
| Server | Hetzner CX33 (4 vCPU, 8 GB) | ~€8.50/month |
| Domain | .com / .dev via Cloudflare | ~€10–15/year |

The web app runs on Cloudflare Workers' free plan ([ADR-0012](adr/0012-web-on-cloudflare-workers.md)); Vercel's hobby tier does not allow commercial use.

---

## 12. Roadmap

| Sprint | Goal |
|--------|------|
| **1 · LRC ingestion core** (done) | Parser, decoder, validator, schema, persistence, admin endpoint |
| **2 · Foundation** (done) | Monorepo + Modulith, docs v2, CI, local stack, architecture tests, parser fixes, song lifecycle, ingestion hardening |
| **3 · Player v1** (done) | R2 audio behind the CDN, cached public song API, Next.js app, synced player, loop and speed |
| **4 · NLP and dictionary** (done) | nlp-service, dictionary import, RabbitMQ pipeline, token linking, DeepL, word card, gender colours |
| **Reliability** (done) | Caching, rate limits, circuit breakers, publishing, the fixes from the code review and the production setup ([plan](RELIABILITY_PLAN.md)) |
| **5 · Accounts** (done) | identity-service, Google login, learner profile, guest merge, the login popup |
| **Backend 1 · Saved words and reviews** | Saved words + sightings (BE-5.4), reviews (BE-5.5), daily goal and the last 7 days (BE-5.8) |
| **Backend 2 · Admin, statistics and privacy** | Progress per level (BE-6.1), admin songs with covers (BE-6.2), token review (BE-6.3), better meanings by themselves (BE-6.6), statistics (STAT-1, STAT-2), export and deletion (BE-6.4), Akkusativ and Dativ (BE-6.5), AI check of the lyrics (BE-6.7) |
| **Backend 3 · Finding songs** | Search (BE-7.1), categories (BE-7.2), sorting and filters (BE-7.3), continue listening (BE-7.5), what people search for (STAT-3), saved words and favourites in pages (BE-7.4) |
| **Server** | A private server, updates with a way back, alarms (OPS-2, OPS-3, OPS-4). Can start any time once the VM is there |
| **Backend 4 · Review words** | New rules for words and breaks (BE-5.10), separate progress for cards and gaps (BE-5.11) |
| **Frontend 1 · Practice** | Review and vocabulary (FE-5.7), daily goal and week (FE-5.8), Fill the gap in Review (LRN-4) and while listening (LRN-2) |
| **Frontend 2 · Admin and launch** | Admin pages, counting listens, privacy pages, onboarding, landing page, security headers, seed songs, README — **launch** |
| **Kubernetes (stretch)** | k3s, Argo CD, CloudNativePG, migration from Compose |

From 31 December 2026 the backend is finished before the next pages are built.

After launch: Grammar focus (LRN-3), upload of an MP3 alone with a speech model that writes the lyrics, AI line explanations (generated once at ingestion), vocabulary coverage per song, level suggestion.

---

## 13. Open decisions
1. Product name and domain.
2. Which openly licensed songs to seed for each level.
