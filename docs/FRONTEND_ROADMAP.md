# Frontend Roadmap

Every frontend ticket from Sprint 3 to launch, in build order. Each ticket follows [DESIGN.md](../DESIGN.md) (tokens, motion, components) and [PRODUCT.md](../PRODUCT.md) (users, voice, onboarding). Backend tickets are listed only where a screen depends on them.

The app is Next.js on **vinext**, deployed to **Cloudflare Workers** (ADR-0012), in `web/`. Stack: TypeScript, Tailwind, shadcn/ui, TanStack Query, Motion, Lucide icons, self-hosted fonts.

**Page by page.** Each page is designed first (two options at 1440 and 390 px, the owner chooses) and then built, in this order: landing page, Home with the left menu (FE-5.15), the player across pages (FE-5.16), song page (FE-5.20), Library (FE-5.21), Saved words (FE-5.22), Favourites (FE-5.23), Review (FE-5.7), Profile and settings, admin panel.

**What we take from other learning sites** (looked at on 2027-01-01, for structure only, never for colours or texts)
- *For v1:* ← / → for the previous and next line, R repeats it, ? lists the keys; a "Following the song" label; "Words in this song" (5 to 10, after FE-5.7); a thin teal line under saved words (FE-5.7); the time left on the Continue card.
- *Later:* a daily missing word without a score; sharing a line as a picture, if the song's licence allows it.
- *Not for us:* streaks, leaderboards, ratings, comments, an endless feed, three columns on the song page, times beside the lines, talking to an AI, paid plans, offer banners.

**Definition of done for every ticket**
- Built only from design tokens; no raw colours, sizes or timings.
- Checked at 390 px and 1440 px, keyboard only, and with `prefers-reduced-motion`.
- Sizes follow the pointer: compact with a mouse, at least 44 px for fingers.
- Text contrast at least 4.5:1; gender never only by colour (word card, screen readers).
- Loading uses skeletons, empty states have one line and one action, errors offer "Try again".
- Unit tests (Vitest) for logic; Playwright for the happy paths named below.
- Server rendering stays light: data that changes per learner is fetched in the browser, so each Worker request stays under the free plan's 10 ms CPU.

---

**Order from here:** the backend is finished first. Then FE-5.13, the redesign (FE-5.14, FE-5.15, FE-5.16, FE-5.20, FE-5.21, FE-5.22, FE-5.23), FE-5.7, LRN-5, LRN-6, FE-5.8, LRN-2 · FE-6.2, FE-6.3, FE-6.6, FE-6.7, FE-6.8, FE-6.4, FE-6.1, FE-6.5 · launch · LRN-3. The tables below keep the tickets by topic.

---

## Sprint 3 · Player v1

| Ticket | What | Design focus | Depends on |
|---|---|---|---|
| **FE-3.3** Next.js on Workers scaffold | `create-vinext-app` in `web/`, `cloudflare.config.ts`, Tailwind with the DESIGN.md tokens (colours, type scale, radii, spacing), self-hosted fonts, motion tokens, shadcn/ui, TanStack Query, Vitest, Playwright, ESLint, CI job, deploy to `*.workers.dev`. **App shell:** sidebar (desktop), collapsed sidebar (tablet), bottom tab bar (phone), page transitions. ADR-0012. | `night` first paint, the token layer, the No-Bounce and Reduced-Motion rules built into the motion helpers | Workers API token (owner) |
| **FE-3.4** Synced lyrics player | `LyricsPlayer` and `LyricLine`: `requestAnimationFrame` sync, binary search for the current line, the **singing line** (size and colour change, pink underline filling over the line's duration), smooth auto-scroll with "Back to line", translation lines. Audio `preload="metadata"` from R2. | Signature motion 4, the One Voice rule | BE-3.1, BE-3.2 |
| **FE-3.5** Player controls | Player bar and mobile mini player with expanding sheet: **morphing play button** with breathing glow, **wave timeline** (sine while playing, straight when paused, seek by click/drag/keys), times in JetBrains Mono, loop line, speed 1 / 0.85 / 0.75 with pitch preserved, translation toggle, space bar. | Signature motions 1–3, blur only on the bars | FE-3.4 |
| **FE-3.6** Songs list and first Playwright test | Song card (cover, title, level badge, no artist), card grid, Library page with level tabs, the **song page header** (280 px cover, title, artist, level; cover shrink on phones), **ambient glow** from the cover, generated artwork for songs without a cover. Playwright: open the list → open a seeded song → the active line changes while playing. | Card hover lift, stagger, glow crossfade | FE-3.5 |
| **FE-3.7** Mini player timeline and play from a line | The phone **mini player** grows to 76 px with the wave timeline along its bottom edge (tap or drag to seek, 44 px touch area). **Playing from a line:** jumps to its start and plays, the loop follows, auto-scroll resumes. Phone: tap anywhere on a line; PC: ▶ in the left column (hover, focus, active line), the translation, the line's empty space; a "Play from: …" button per line for keyboards and screen readers. Scrolling never changes the time. | The Lyric line table, ▶ never pink | FE-3.6 |

*Proposed:* move the guest part of **onboarding** (FE-6.1, below) to the end of Sprint 3, so the first public demo already greets the visitor and shows their level's songs. It needs only the browser, no backend.

## Sprint 4 · NLP and dictionary

| Ticket | What | Design focus | Depends on |
|---|---|---|---|
| **FE-4.8** Word tokens and word card | Every word a button; nouns in their gender colour with the `m`/`f`/`n` marker; the legend in the song header; separable-verb partners highlight together; the **word card** (popover on desktop, bottom sheet on phones) with lemma, article, word type, meanings, Replay line (plays the line once); opening pauses the audio. **Phone:** press and hold a word (500 ms, plum highlight, no copy menu) to open it, while a tap still plays from the line; the **press-and-hold hint** toast (7 s, until dismissed or used). **PC:** click a word. Tapping a word with translations off shows that line's translation. The **guest lookup limit** (5 a day, counted in the browser) and its card. | The Marker rule, word-card pop with `spring-soft`, the hint toast | BE-4.7 |

## Reliability

| Ticket | What | Design focus | Depends on |
|---|---|---|---|
| **REL-8** Player fixes | One player module hides the audio element, the loop and the line sync. Dragging the timeline keeps auto-scroll; an error with "Try again" when the audio can't load; the wave eases out over 450 ms on pause; Tab stays inside the open player sheet. | Signature motion 3, errors with "Try again" | FE-3.7 |

## Sprint 5 · Accounts and review

| Ticket | What | Design focus | Depends on |
|---|---|---|---|
| **FE-5.6** Auth and guest merge | A popup over any page to sign up (prefilled with the onboarding name) and log in, **Continue with Google**, verify email, reset password, "Keep me signed in", sign out here or everywhere; guest data (name, hints seen; more once onboarding asks for it) sent once on sign-up, then cleared; the word card reopens after sign-up or log-in. The **sign-up prompt** for guests from the lookup limit; learners have no lookup limit. Account block switches from guest to learner. Review and Vocabulary show an example. | Calm forms, inline errors with icon and sentence | ID-5.1, ID-5.2, ID-5.9, BE-5.3 |
| **FE-5.13** Favourite songs | A heart on every song card, the song of the day and the song page. Favourites page: sidebar link on PCs, a link in the Library everywhere. Guests log in from the heart, then the song is added. Backend: `/api/favourites`, in the export and deleted with the account. | Light teal, never pink; changes at once | FE-5.6 |
| **FE-5.20** Lyrics page | Design 2B: on a PC the song and its player beside large lyrics, on a phone a player without a box. Translations under the sung line, and under every line when paused. The word card in the cover's place or under its line, with **Hear the line** and **Save word**; a pending save completes after sign-up or log-in | Lines grow, fade and make room; the stopped line stays | FE-5.16, BE-5.4 |
| **FE-5.21** Library | Option 1: categories with at least three songs, one row with the levels, "Not completed" and "Sort by", then the song cards. "Not completed" works for guests too, and its cards go on where somebody stopped | The address keeps the choice; the orders come from the backend; works at 390 and 1440 px |
| **FE-5.22** Saved words | Option 1: a list with the word, its meaning and its line; the open word beside it on a PC, in the list on a phone. The backend searches, filters by der, die, das, verbs and other, and sorts | The cover plays only the line; removing has Undo; nothing jumps when a word opens; works at 390 and 1440 px |
| **FE-5.23** Favourites page | The newest covers at the top, then the songs as rows: play in place, category, level, length, progress of a started song, heart. With empty, guest, loading and error states | The heart has Undo and keeps the place; a started song goes on where the learner stopped; works at 390 and 1440 px |
| **FE-5.7** Review | Done, with Fill the gap in Review (LRN-4): word cards that turn, gaps to type, random words, two free words a day for guests, *"5 words are ready to review."* after a song. Still open: words that are already saved show **Saved** in the word card of a song after a reload. | One card at a time, gentle card transitions | BE-5.5 |
| **FE-5.8** Daily goal and week | Today's goal and the last seven days in the account block, Home's card *"5 moments are waiting for you"*, the summary every three days. | Steady Numbers rule | BE-5.8 |
| **FE-5.10** Clearer song screen | The active line lights up word by word; the "der die das" legend with letters to switch on; loop and speed in the mini player; thin PC header; word panel on wide screens. | Sound, Marker and Follow-the-Song rules | FE-4.8 |
| **FE-5.11** One row per line | Every line and translation on one row with even gaps; the active line in the middle; no letters on nouns and no colour moving through the line until words have times. | Marker and Follow-the-Song rules | FE-5.10 |
| **FE-5.12** Home, Library and brighter covers | Home with continue listening, the song of the day and songs by level; larger Library cards while there are few songs, with the length and a play sign; covers that fill their square. | Sound Rule, ambient glow | FE-5.11 |

## Redesign: Deutify

New name, colours and sizes, before more pages are built in the old look. Rows above and below describe finished tickets as they were built; DESIGN.md has the rules of today.

| Ticket | What | Design focus | Depends on |
|---|---|---|---|
| **FE-5.14** Name, colours and sizes | Deutify in the wordmark, page titles and emails. Colours named by their job, amber for sound, violet level badges, calm cards. Smaller sizes for a mouse, 44 px and more for fingers; long lyrics take two rows from 15 px down; focus rings in light violet. | Sound and Fill-Not-Text rules, sizes follow the pointer | FE-5.13 |
| **FE-5.15** Menus | Phone: top bar and a menu from the left instead of the bar at the bottom, a dot for due reviews, Back on the song page. PC: the sidebar opens when the mouse rests on it, stays open until closed and moves the page aside; Ctrl+B. | Navigation, `100dvh` and safe areas | FE-5.14 |
| **FE-5.16** Two players | One player for the whole site, so the song plays on between pages. Song player on the song page, mini player elsewhere, nothing without a song. The word card pauses and plays on. Title, cover and controls on the lock screen (Media Session). Tried on a real Android phone and iPhone. | The two players | FE-5.15 |
| **FE-5.17** Home page | The song somebody left at the top with its line, the other started songs, new songs and categories in rows, and search. The player reports the place in a song and when it is finished. | The stage, rows that swipe | FE-5.15 |

## Sprint 6 · Levels, admin and launch

| Ticket | What | Design focus | Depends on |
|---|---|---|---|
| **FE-6.1** Onboarding and Home | The three onboarding screens (name, level, why German) with option cards and sideways step motion; *"Your A2 songs are ready"*; **Home** in full (continue listening and songs by level come with FE-5.12): welcome line with the name, reviews due, your level first, recently added; completion tracking ("4 / 12 completed" per level); Settings for all onboarding answers. | Option-card selection, staggered Home sections | BE-5.3 (learner fields), BE-6.1 |
| **FE-6.2** Admin songs | Song list with statuses and failure reasons, upload form (audio, `.lrc` or pasted text, title, artist, level, license and note, **cover and cover note**), sync preview with the real player, duration read from the audio file. **A warning when the analysis is done and words have no meaning**, with a link to them. **Places the AI marked in the lyrics**, one decision per mark: play the line, then take a suggestion, type the right words or the whole line, or ignore it. "Continue" once for the whole song. No button that accepts all. Work-tool style. | Dense tables, no glow | BE-6.2, BE-6.7 |
| **FE-6.3** Token review | The word list of a song with **words without a meaning highlighted**. Link a word to another entry, here or in the whole song, mark names and sounds, choose up to three of the entry's meanings and their order for this line, edit line translations, publish (needs a level and no unmatched words). **Cases:** confirm all that agree at once; where our rule and the AI differ, both answers and their reasons. | Work-tool style | BE-6.3, BE-6.5 |
| **FE-6.4** Privacy pages | Impressum, Datenschutz (naming Cloudflare, R2, Resend, Grafana as processors, and that the admin can see the list of learners), credits footer (Wiktionary CC BY-SA), data export and account deletion in Settings. | Read mode, 65ch | BE-6.4 |
| **FE-6.5** Landing page | The public front door in **Persuade** mode, as in DESIGN.md → Layout → Landing page. "Start listening" leads to Home, and into onboarding once FE-6.1 is there. Home moves to `/home`. Figtree and the new logo come with it. No invented testimonials. | Bolder within the same tokens | FE-3.x, FE-6.1 |
| **FE-6.6** Reporting listens | The player reports listens, full listens, word lookups and line replays in one small message; nothing visible for the learner. | None | STAT-1 |
| **FE-6.7** Statistics page | Listens per song (today, 30 days, total), share of full listens, most looked-up words, words without a meaning, most replayed lines. | Work-tool style, plain tables | STAT-2, FE-6.2 |
| **FE-6.8** Learners page | Totals per level and reason, the list with search by email, and one learner's details next to it, loaded on click: account, level, reasons, last active day, finished songs with how many times. | Work-tool style; only for looking | BE-6.8, FE-6.2 |

## Learning features

Rules and order: PROJECT_SPEC 6.7; statistics: 7.9.

| Ticket | What | Design focus | Depends on |
|---|---|---|---|
| **LRN-1** Key forms | The word card shows the plural of a noun, and present, past and perfect of a verb. | Two or three quiet lines, no table | Reliability sprint |
| **LRN-5** Der, die or das | A third exercise under Review: hear the line, choose the article of its noun in three colours. Only nouns whose gender is known. It has its own progress. | One tap per word, no typing; the colours always with their word | FE-5.7 |
| **LRN-6** Exercises that grow | The answers of all learners say how difficult a word is, without names. Easier words come first. A gap starts with the word alone, later with its article, then with two words of the line; the sound always stays. The admin sees the hardest words of a song. | Nothing says "level up": it just becomes a little harder | FE-5.7 |
| **LRN-2** Fill the gap | Optional: type the missing word, with forgiving spelling; pause, skip, replay. | The input sits in the line; errors with icon and sentence | FE-5.6 |
| **LRN-3** Grammar focus | Optional: show Akkusativ, Dativ or both. A small "Akk" or "Dat" after the group; **no box, line or background**. The reason is two short lines in the word card. Verbs are never marked. | Only the small label, in words and not in a gender colour (DESIGN.md, Word card) | BE-6.5, FE-6.3 |

## After launch

- "Explain this line" panel (AI, generated once at ingestion).
- "You know X % of this song".
- Light theme (only if learners ask for it).
