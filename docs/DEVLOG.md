# Development Log

## 2027-01-02 — FE-5.7, LRN-4: Word cards and Fill the gap

- Review opens two pages in the menu, each with the number of words that wait. The menu only counts; it never picks words
- Word cards turn and keep the word in its place. Easy and Hard are saved at once, with Undo. A hard word comes back tomorrow
- Fill the gap: hear the line, type the word. It forgives missing umlauts and capitals, gives one hint that fits the mistake, and shows the translation only when the gap is solved
- A gap solved after a hint is not "known": the word comes back after the same break. The kind of mistake is stored, not the text
- No word is in both exercises on one day, and each has its own mixed order
- Opened again without an answer, a round has another order and one or two other words. Saved and answered words stay
- On a PC both pages fit the window without scrolling. On a phone a swipe moves to the next card
- A song plays on during the review until the learner asks for a line. A new gap doesn't play by itself
- Random words for somebody who hasn't played a song, or has no words left, from songs of their level
- Guests get two cards and two gaps a day. Their browser picks and counts them
- After a song: "5 words are ready to review." The browser tells its timezone, so a day ends at the learner's own midnight

**Branch:** `feature/FE-5.7-review-exercises`

## 2027-01-02 — FE-5.23: Favourites page

- Favourites have their own look: the three newest covers at the top, then the songs as rows
- A cover plays the song without leaving the page. A started song shows the time left and goes on from there
- The heart takes a song out, with Undo for 7 seconds that puts it back in its place. Saved words and Favourites share this code

**Branch:** `feature/FE-5.23-favourites`

## 2027-01-02 — FE-5.22: Saved words

- Saved words have their page: every word with its meaning, the line it was heard in and its song
- The backend searches them in German and English, also without umlauts, filters by der, die, das, verbs and other, and sorts by newest, oldest and most heard
- The Play button on a cover plays only that line. A song that was playing stops and waits
- On a PC the open word has its own column, so the list never jumps. On a phone its row grows
- "Saved" in the open word, or the bookmark at the end of a row, takes a word out. It is deleted only after 7 seconds, so Undo loses nothing that was learned
- Empty pages stand in the middle of the screen: the page's sign in a soft light, a sentence and a button. No example words, also in Review
- Open: "Saved" in the lyrics after a reload comes with FE-5.7

**Branch:** `feature/FE-5.22-saved-words`

## 2027-01-02 — FE-5.21: Library in the new design

- Everything is on one screen: the search, the categories with at least three songs, one filter row and the songs
- "Not completed" shows the songs somebody started, with their progress. A card or its Play button goes on where they stopped. Guests have it too
- Songs can be sorted: latest, most listened, most favourited, shortest first. The backend says which of them make sense now
- The address keeps the choice, so Back from a song returns to the same list

**Branch:** `feature/FE-5.21-library`

## 2027-01-02 — FE-5.20: Lyrics page in the new design

- On a PC the cover, title and player stay on the left, and large lyrics run on the right. Phones and tablets have a row at the top and a player without a box at the bottom
- While the song plays, only the sung line is translated. When the learner pauses, every line is, and the line they stopped at keeps its place. Opening a word doesn't change that
- Translations are bigger and in soft lavender, also on Home and the landing page
- The word card takes the cover's place on a PC and opens under its line on a phone. "Hear the line" plays only that line
- "Save word" works: it saves for Review and Saved words, and a second press takes the word out. A guest signs up first, then the word is saved
- The small player on phones has its timeline above the buttons, like the lyrics page
- Phones have a large cover at the top, and the lyrics move under it. Scrolling shrinks the cover into a row and gives the lyrics the whole page; at the top, or with a press on the small cover, it is large again
- The page follows the song by itself. Scrolling is free in both directions; whoever scrolled ahead is picked up once the sung line gets there. "Back to the song" is called "Back to line" now
- Pausing and changing lines is smooth and nothing shakes: the lines get their new places once and only glide, instead of growing little by little
- On phones all lyrics have one size, 22 px
- More room between the lines, and a clearer fade with distance from the sung one
- Every player has a button that goes back 5 seconds; repeat is only on the lyrics page now
- Two very quick presses on Play no longer count as one
- Space plays and pauses on every page, also after a click on another button; not while writing, and with Tab it still presses the focused button
- Open: after a reload a saved word shows "Save word" again, until FE-5.7 loads the list. Saving it twice does no harm

**Branch:** `feature/FE-5.20-lyrics-page`

## 2027-01-02 — FE-5.16: One player for the whole site

- A song plays on when the learner goes to another page. There, a small player has the title, Play, the timeline and Close; a press on the title leads back to the line
- The song page has its own bar with speed, repeat and translations; looping a line is gone, because a tap on the line repeats it. On phones it replaces the small player and its sheet
- A word card pauses the song, and closing it plays on from the same moment. In Review and Saved words the song plays on
- Home's top song is a player too: it plays without leaving the page and shows the line that is sung, with its translation. The small player only appears when the top one is scrolled away
- Play on a song card starts the song where the learner is. Repeat plays the whole song again
- A page that is loaded anew brings the song back at the same moment; it plays on if the browser allows it
- Title, cover and controls for the lock screen and media keys. Not yet tried on a real phone

**Branch:** `feature/FE-5.16-player`

## 2027-01-01 — FE-5.17: Home page with the song you left

- Home starts with the song somebody left and the line where they stopped; on a first visit with the song of the day
- Up to ten started songs, each can be removed with Undo. Guests keep them in the browser, and they move to the account at sign-up
- The player now tells the backend the place in a song and when it is finished; until now an account never got either
- New songs and categories in rows, and search by song, artist or level, whose songs show in the library
- Song cards have no border any more

**Branch:** `feature/FE-5.17-home`

## 2027-01-01 — FE-5.15: Phone menu and a sidebar that stays open

- Phones have a top bar with the page's name and a menu from the left; the bar at the bottom is gone, so lyrics get its room. The song page has Back there instead
- The sidebar opens when the mouse rests on it for 200 ms, with its button or Ctrl+B, stays open until it is closed and moves the page aside
- "Vocabulary" is called "Saved words"; hearts are red, Review has a new symbol in amber, Saved words a blue bookmark
- Still to come: the number of due reviews and the dot on the menu button (FE-5.7)

**Branch:** `feature/FE-5.15-menus`

## 2027-01-01 — FE-6.5: Landing page

- `/` is the landing page with a large wave, over which the amber runs in a loop together with the lyrics; Home moved to `/home`, and whoever is signed in goes there at once
- Four real songs from different categories and with different covers; `GET /api/songs` and the search send each song's categories
- The lyrics in the hero are our own example and have no sound yet
- Figtree replaces Inter; the new logo is in the sidebar and the browser tab
- The page is in the HTML from the start, without the fade-in of the other pages

**Branch:** `feature/FE-6.5-landing-page`

## 2027-01-01 — BE-5.11: Separate progress for cards and gaps

- Word cards and Fill the gap use the same words, but each has its own breaks, answers and undo (migration V30)
- A gap comes with the der/die/das before its noun, also with adjectives in between
- Removing a word from one exercise leaves the other as it is
- The daily goal counts a word once, also when it was practised in both
- The download of one's own data shows both

**Branch:** `feature/BE-5.11-separate-progress`

## 2027-01-01 — BE-5.10: Words from every played song

- Every song played for ten seconds gives words for the review; it needn't be finished (ADR-0018, migration V29)
- Five new words a day, mixed from the songs played last, and five more on request
- A saved word returns by itself after its break; a picked one waits until its song is played again
- The backend suggests the song in which most words wait, and a song to listen to next
- Played songs are in the download of one's own data, and deleted with the account

**Branch:** `feature/BE-5.10-review-words`

## 2027-01-01 — BE-7.4: Saved words and favourites in pages

- Both lists come 20 at a time, like the library; an offline favourite leaves no gap in a page
- The hearts get a short list with the ids of all favourites, so an old favourite still has a filled heart
- The Favourites page has "Show more songs"
- A song that moves to the next page while somebody reads is shown only once, in the library too

**Branch:** `feature/BE-7.4-pages`

## 2027-01-01 — STAT-3: What people search for

- The admin sees the most frequent search texts and the ones that find no song, for today, 30 days and in total
- Only totals per day are stored, never who searched; texts are deleted after 12 months (migration V28)
- Text with an @ or with six digits or more isn't kept, because it can be an email address or a phone number
- The page will report a finished search itself, because Cloudflare answers many searches without the backend
- Traefik limits these messages together with the listens

**Branch:** `feature/STAT-3-search-counts`

## 2027-01-01 — BE-7.5: Continue listening

- Each learner has a list of the songs they started but didn't complete, the last played first, with the place where they stopped
- Ten songs at most; an eleventh deletes the one played longest ago (migration V27)
- A song can be removed and the removal undone; it comes back only when played again 24 hours later or more, and then we forget that it was removed
- A guest's list moves to the account at sign-up
- The list is in the export and is deleted with the account
- The library's filter "Not completed" will show this same list

**Branch:** `feature/BE-7.5-continue-listening`

## 2027-01-01 — BE-7.3: Sort and filter the library

- The library shows the newest songs first instead of A to Z; it can also sort by most listened (30 days), most favourited and shortest
- Filters for level and category
- Most listened and most favourited are only offered once at least three songs have real numbers
- A song that was offline isn't new again: the day it first appeared is kept (migration V26)
- The admin's list can be sorted by title

**Branch:** `feature/BE-7.3-sorting`

## 2027-01-01 — BE-7.2: Categories

- The admin creates categories such as "Before sleep" and gives a song up to three
- A song shows its categories and each opens with any number of songs; lists offer only those with three published songs or more
- A new name keeps the old address; every change clears the cached library

**Branch:** `feature/BE-7.2-categories`

## 2027-01-01 — BE-7.1: Search songs by name, artist and level

- `GET /api/search?q=` finds published songs, 20 a page; "A2 sommer" looks for a word at one level
- "fur" and "fuer" find "für"; when nothing is found, the answer has the songs that are written almost the same
- PostgreSQL does it with its own extension `pg_trgm`: no new service and no new library
- The spec has the plan for categories, sorting and filters, continue listening, counted searches and pages for saved words (section 7.12)

**Branch:** `feature/BE-7.1-search`

## 2027-01-01 — REL-11: The backend services in one folder

- `backend/` now holds all three services: `lyricsync-service` (before: `backend/`), `identity-service` and `nlp-service`
- Only folder paths changed: package names, Docker names, database and volumes are the same
- CI still tests only the service that changed

**Branch:** `chore/REL-11-backend-folder`

## 2027-01-01 — Song cards in one line

- A title of two lines made its card longer than its neighbours: now all cards in a row are equally high
- The heart on a cover is smaller (32 px circle) and lies 8 px inside the corner, instead of on it; fingers still get 44 px

**Branch:** `fix/FE-3.6-song-card`

## 2027-01-01 — FE-5.14: Deutify: name, colours and sizes

- The product is called Deutify; the code keeps `lyricsync` (ADR-0017)
- Colours are named by their job, so a light theme can follow. Amber means sound, levels are violet, cards are calmer
- Sizes follow the pointer: compact with a mouse, 44 px and more for fingers
- Rules for the next two tickets: a menu from the left on phones, a sidebar that stays open, one player for the whole site and controls on the lock screen
- Arabic translations are planned for v2, a light theme for v1.1

**Branch:** `feature/FE-5.14-deutify-look`

---

## 2026-12-31 — BE-6.8: The admin's list of learners

- A page of 20 learners with email, name and level, search by email, totals, and one learner's details on demand
- The emails are in the identity-service and the names in the backend: one question and one query for a whole page. A test compares the queries for 1 and 20 learners, so no N+1 can come in
- Counts how often a learner finished a song; it is in the export and goes with the account
- The identity-service checks the role in its database, not only in the token
- Fixed: two first Google sign-ins at the same moment could ask a new user for a password they don't have. CI met it by luck; now a test meets it every time

**Branch:** `feature/BE-6.8-admin-users`

---

## 2026-12-31 — FE-5.13: Favourite songs

- A heart on song cards, the song of the day and the song page, and a Favourites page with the newest first
- The song list stays the same for everybody and cacheable: the hearts come from one request of their own
- The heart changes at once and goes back if it can't be saved. A guest signs in first, then the song is added
- Favourites are in the export and go with the account. An offline song is hidden and returns

**Branch:** `feature/FE-5.13-favourite-songs`

---

## 2026-12-31 — BE-6.7: An AI marks misheard lyrics

- After an upload, the AI reads the whole song and marks places that may be misheard. The song waits as a DRAFT until the admin has decided; without marks it goes on by itself
- One decision per mark: take a suggestion, type the words or the whole line, or ignore it. All corrections go into the lyrics together, with one analysis and before the translation
- Test on one song with known mistakes: 9 of 11 found, 4 with the right words. It can't hear, so nothing is accepted automatically
- Asking for similar sounding words, with a fixed JSON form, was better than the first question. Three other models weren't better and cost more (PROJECT_SPEC 7.10)

**Branch:** `feature/BE-6.7-lyrics-check`

---

## 2026-12-31 — BE-6.5: An AI as second opinion

- When a song is analysed, an AI on Cloudflare names the case of every group the rules proved, without seeing our answer. It decides nothing (ADR-0016)
- "Confirm all" leaves out what the AI sees differently, and by default also what it wasn't asked about
- Asked once: a repeated line and a new analysis cost nothing. No key, the free limit or an outage only leave the opinion empty
- Reasons are one short line now: *durch + Akkusativ*, *verstehen + Akkusativ*. The verb's base form comes from the dictionary, because the analysis invents some (*malst* became *malsen*)
- Correction: *ohne die Nacht, die mich hält* was counted as a mistake of the rules, but they were right. One known wrong case is left, and the AI noticed it

**Branch:** `feature/BE-6.5-ai-second-opinion`

---

## 2026-12-31 — BE-6.5: Second AI test, and how cases will look

- 91 words in difficult lines: the AI got 81 right, 82 with a better question. It noticed one of the two wrong cases our rules still give, so it stays in the plan as a second opinion (PROJECT_SPEC 7.10)
- Grammar focus (LRN-3) without a box or line: a small "Akk" or "Dat" after the group, and the reason in the word card

**Branch:** `docs/BE-6.5-word-card-cases`

---

## 2026-12-31 — BE-6.5: Akkusativ and Dativ with proof (rules)

- The nlp-service reports a case only if its model and a fixed grammar rule agree, together with the rule and the word that settles it
- 229 words with answers fixed before the rules were written: 153 found (67 %), none wrong. 78 lines without commas, where a subject looks like an object, are not marked wrongly; three kinds of mistakes are left to the admin (`nlp-service/README.md`)
- The swap check (a name in the object's place) removed 5 of the object rule's last 6 mistakes in such lines, but also 7 of its 13 right answers in the 229 words. The other rules read the case from a word's form, so a swap adds nothing there
- The admin confirms, changes or hides each case, or confirms all open ones; decisions survive a new analysis
- `GET /api/songs/{slug}` shows learners only confirmed cases, with a short reason
- First test of an AI as second opinion: 221 of 229 words right, and it agrees with everything the rules proved (PROJECT_SPEC 7.10). Still to do: lines in which the rules are wrong

**Branch:** `feature/BE-6.5-prove-cases`

---

## 2026-12-31 — BE-6.4: Data export and account deletion

- `GET /api/me/export`: one JSON file with the account, settings, finished songs, saved words and reviews. The backend gets the account's part from the identity-service with the learner's own token; without an answer there is no file
- `DELETE /api/auth/account`: with the password, or after a Google login in the last 10 minutes; wrong passwords are slowed down like at the login
- `AccountDeleted` through the outbox and RabbitMQ; the backend deletes the learner with everything
- The deleted id is kept for 30 days, so that a token that is still valid, or a late message, can't bring the learner back
- A test fails when a new learner table isn't in the export
- Planned: an AI check of the lyrics (BE-6.7) and a second opinion on cases (BE-6.5)

**Branch:** `feature/BE-6.4-export-and-deletion`

---

## 2026-12-31 — STAT-2: Statistics for the admin

- Listens per song: today, the last 30 days and in total, sortable, with the share that reached the end; a song without a listen shows 0
- The most looked-up words, and those that still have no meaning, with the songs they are in
- The most replayed lines of a song, with their text
- The catalog offers `AllSongs` for this: titles, lines and unmatched words, also of offline songs

**Branch:** `feature/STAT-2-admin-statistics`

---

## 2026-12-31 — STAT-1: Count listens, lookups and line replays

- `POST /api/listens` takes the numbers of one listen, also from guests; the player sends them with FE-6.6
- A new module and schema `statistics` with totals per day: no account, guest id, IP address or exact time
- Lookups count per base form, so gehst and ging are both gehen; words without a meaning count too
- The database adds up, and rows are written in one order, so messages at the same moment all count without a deadlock
- Its own limits in production: 60 messages a minute per visitor, 20 KB each

**Branch:** `feature/STAT-1-count-listens`

---

## 2026-12-31 — BE-6.6: Choose the fitting meanings automatically

- The meaning found in the line's English translation comes first; without a match the dictionary's order stays
- Long notes in brackets are left out for learners, the admin still sees them
- Decided when a song is read, so songs that are already published get it too
- `heut` leads to heute: a word the analysis takes for an adjective can be an adverb
- `viele` leads to viel: the dictionary lists it as an adjective, viel only as a determiner and a pronoun. Needs a new import of the dictionary

**Branch:** `feature/BE-6.6-fitting-meanings`

---

## 2026-12-31 — BE-6.3: Check words and their meanings

- The admin sees every word of a song; words without a meaning are named in the song, for a warning after the upload
- A word can be linked to another entry, here or in the whole song, or marked as a word that needs no meaning
- Up to three of the entry's meanings can be chosen for a word in its line; saved words and review cards show them too
- Decisions are kept apart from the tokens, by line and position, because every analysis writes the tokens again
- A song with undecided words can't be published

**Branch:** `feature/BE-6.3-check-words`

---

## 2026-12-31 — BE-6.2: Admin song list, covers and corrections

- `GET /api/admin/songs` lists every song with its status, failure reason, level and unmatched words
- The admin can change title, artist, level, license, lyrics, translations and the cover; the address of a song stays
- New lyrics start a new analysis. Lines whose text stays keep their id and translation, so learners' saved words still find them
- Lyrics of a published song are refused until it is offline; everything else changes in the library at once
- Covers: JPEG, PNG or WebP up to 2 MB, checked by their bytes, named by their hash; an unused file is deleted
- Two changes at the same moment: the second one gets a 409 instead of overwriting the first

**Branch:** `feature/BE-6.2-admin-songs`

---

## 2026-12-31 — BE-6.1: Progress per level

- `GET /api/progress` gives completed and published songs per level, and the ids of the completed ones
- It has its own address, because the song answers are cached and the same for everybody
- A song that was taken offline leaves both numbers and returns with its completion
- `SongCompleted` is published for the first time only; `RETURNING` tells which songs were new

**Branch:** `feature/BE-6.1-progress-per-level`

---

## 2026-12-31 — BE-5.8: Daily goal and the last 7 days

- A day is done with one finished song or three reviewed words. `GET /api/me/week` gives today, the last seven days and the learned words
- No streak: a missed day is only shown as missed. Days before signing up are neither done nor missed
- Every three days a summary of the known and not yet known words, each counted once by its last answer
- A finished song now counts on every day it is played, so the days have their own table
- The goal of 10 to 40 reviews is gone from the learner, the API and the database

**Branch:** `feature/BE-5.8-daily-goal`

---

## 2026-12-31 — BE-5.5: Review cards

- Two answers and fixed breaks (3, 7, 14, 30 days, then learned) instead of FSRS (ADR-0015)
- A finished song gives five words, or none if the learner saved two of its words themselves. Helping verbs are left out
- Every answer keeps the state before it, so the last one can be undone. A second click finds the word no longer due and changes nothing
- Changes lock the learner first: finishing a song twice at the same moment brings five words, not ten
- A removed card stays in the table, so no later song brings the word again

**Branch:** `feature/BE-5.5-reviews`

---

## 2026-12-31 — BE-5.4: Saved words, and the backend first

- `POST /api/vocab` takes only the word in the song; entry, song and line follow from it. The same word in another line adds a sighting
- A sighting points at the line, not at the token, because a new analysis gives every token a new id
- Saving uses `ON CONFLICT DO UPDATE`: a double click saves once, and the row is locked until the line is added
- The list asks the dictionary once and the catalog once, however many words there are
- The word of an unpublished song stays, without its line
- New order of work: the whole backend first, then the pages. The admin, statistics and privacy work is split into backend and web tickets

**Branch:** `feature/BE-5.4-saved-words`

---

## 2026-12-30 — FE-5.6: Login popup and a sidebar that opens on hover

- Sign up, log in, forgot password, confirm email and connecting Google are steps of one popup over the current page. The addresses in our mails and Google's way back open it too
- The browser remembers that somebody signed in, because no script can read the login cookies. Guests cost no request
- The session renews itself every 12 minutes; the access token lives 15
- After signing in from the lookup limit, the word the guest wanted opens
- The sidebar shows only icons and opens under the mouse or the keyboard, over the page. It can be pinned. At the bottom: "Guest", or the learner's name and signing out
- Review and Vocabulary show an example of what will be there
- Save to review moves to FE-5.7, because the backend can't save words before BE-5.4

**Branch:** `feature/FE-5.6-login-popup`

---

## 2026-12-30 — FE-5.12: Home, Library and brighter covers

- `teal` was missing in the running app: Tailwind leaves out tokens that no class uses, and the covers read theirs directly. All tokens stay now, and a browser test checks it
- Covers fill the whole square with a bright colour pair. Pink is left to sound
- Home: continue listening, a song of the day and songs by level. Part of FE-6.1, brought forward
- Continue listening goes on where the learner stopped. Only this browser knows the place
- Library: larger cards while there are few songs, the length on each card, a play sign on hover, and levels that can be linked

**Branch:** `feature/FE-5.12-home-and-library`

---

## 2026-12-30 — OPS-5: Steadier CI runs

- The browser for the tests is installed without system packages. The runner already has the libraries; the rest were fonts, and a slow mirror once took 8 minutes for them. A cache for the browser wouldn't have helped: it downloads in a second
- Dependabot leaves TypeScript 7 out until typescript-eslint supports it
- The jobs of the backend and the identity-service stop after 20 minutes

**Branch:** `chore/OPS-5-steadier-ci`

---

## 2026-12-30 — ID-5.9: Continue with Google

- Login with Google (OpenID Connect) through Spring Security's OAuth client. It ends in the same two cookies as the login with a password
- People are found by Google's permanent id, never by the address. We ask Google only for the address, and forget its tokens at once
- If the address already has an account, its password is asked for once. Until then nothing is connected
- The server keeps no session: a short cookie remembers a started login, so an answer counts only in the browser that asked
- After the login only our own pages are possible targets
- Without a client id there is no Google login. The tests use a fake Google

**Branch:** `feature/ID-5.9-google-login`

---

## 2026-12-30 — BE-5.3: The learner, and a lock on the admin area

- The backend checks login tokens with the public keys of the identity-service (Spring Security). Every address is closed unless it is opened on purpose
- Adding, publishing and analysing songs needs an admin. Traefik lets `/api/admin` through now, with a low limit for uploads
- An old login cookie must not close the public songs, so the token isn't even read there
- New module `learning`: the learner with name, level, reasons, daily goal, timezone, settings and hints; completed songs; the guest's data taken over once
- The learner comes from `AccountCreated`, or from the first request if the browser is faster than RabbitMQ
- `GET /api/songs` and `GET /api/songs/{slug}` return the song's `id`, so the player can say which song was completed
- The scripts for the tests log in like everybody else

**Branch:** `feature/BE-5.3-learner-and-admin-check`

---

## 2026-12-30 — ID-5.2: Confirming the email, and new passwords

- Confirm the address, "Forgot password", and changing the password while signed in
- Mails go through Resend, without a new library. Without a key they are written to the log, but only where `MAIL_TO_LOG` allows it: the links in them open accounts
- The database never holds a usable link: the request waits in the outbox without a token, and the token is made at the moment of sending
- The token stands after a `#` in the link, so it reaches no server log
- Whether an address has an account is looked up in the background, so neither the answer nor its time tells
- A new password signs in at once. Otherwise somebody who keeps trying wrong passwords could still make the owner wait
- No circuit breaker for Resend: nobody waits for a mail, and the outbox tries again every minute for an hour
- The pages behind the links come with FE-5.6

**Branch:** `feature/ID-5.2-account-emails`

---

## 2026-12-30 — ID-5.1: The login service

- New `identity-service`: sign-up, login, staying signed in, signing out here or everywhere
- Two rules contradicted each other: sign in at once, and never tell who has an account. Owner's decision: sign in at once
- Added by the owner: the password can't contain the name from the email address
- Only 54 of the 10,000 most common passwords pass our own rule, and *password12* isn't among them. So common words with numbers around them are refused too
- A login is a row of its own, and ending it deletes the row: a thief and an honest tab at the same moment can't leave half a login
- Tries are counted before the password is checked, so many at the same moment can't slip through
- Found by trying the running service: about half of all first logins were refused with "Wait 0 seconds", because PostgreSQL rounds the time up to microseconds. The tests' clock stood on whole seconds and hid it; now it has nanoseconds
- The backend doesn't check the tokens yet; that is BE-5.3. `/api/admin` stays closed on the server
- Known limit: somebody who tries wrong passwords without a pause can make the owner of the address wait. "Forgot password" (ID-5.2) is the way around

**Branch:** `feature/ID-5.1-identity-service`

---

## 2026-12-30 — LRN-1: Key forms on the word card

- A noun shows its plural ("die Herzen"), a verb its present, past and perfect ("er ruft an", "er rief an", "er hat angerufen")
- The Wiktionary import builds them once and stores them ready to read, so the song response only copies them and a tap still needs no request
- The rules were tried on all 63,000 noun and verb records first. That found *es regnet*, *er beeilt sich*, *die Deutschen*, wrong plurals in some tables (*Seehünde*), and two words behind *Ton*, *reisen* and *bewegen*
- When unsure, the form is left out
- The dictionary has to be imported once more

**Branch:** `feature/LRN-1-word-forms`

---

## 2026-12-30 — FE-5.11: One row per line

- Tried with the first real song: long lines left uneven gaps, and the colour moving through a line didn't match the voice
- Every line and translation stays on one row. The browser measures the text, and CSS picks the size that fits: `min(normal size, row width / text width)`. Largest size on PCs 40 px → 32 px
- The active line rests in the middle between the top bar and the player, from the first to the last line. The page no longer scrolls before the song starts
- Gone: the moving colour (it returns when we have a time for every word) and the switch for `m`, `f`, `n`

**Branch:** `feature/FE-5.11-one-row-lines`

---

## 2026-12-30 — FE-5.10: Clearer song screen

- The active line lights up word by word instead of the pink underline: 70 % of a word's colour before it's sung, all of it after. A gradient clipped to the text, moved by one CSS variable
- `m`, `f`, `n` are off at first. "der die das" is always in sight at the top, explains the colours and has the switch. The word card says "Noun, masculine"
- Phone: small cover beside the title, a bar with Back, Loop and Speed in the mini player (84 px now), and a word card that never covers its line
- PC: the header becomes a thin bar when the song starts; from 1320 px the word card is a panel beside the lyrics
- A line keeps its height when it becomes active: the room for the large size is always reserved. Active size on phones 28 px → 24 px
- Loop works before the first line and takes that line
- Fixed: with reduced motion, every page stayed 8 px too low
- The hint shows once per browser, on PCs too ("Click a word…"). Before, it came back if nobody dismissed it

**Branch:** `feature/FE-5.10-clearer-song-screen`

---

## 2026-12-30 — REL-8: One player module

- `SongPlayer` owns the audio element, the loop, the replayed line and the line being sung. It knows nothing about React, so 23 tests run without a browser. Before, three hooks passed refs to each other
- Audio that can't load: "We couldn't play this song." with "Try again", which goes on at the same place and speed
- A finger on the timeline no longer stops the auto-scroll, and a jump in the song follows it again
- The wave eases out over 450 ms on pause. It started again flat before, because its height was lost with every play and pause
- Tab stays inside the open player sheet, with the same code as the word card
- A looped last line plays on when the file ends with it
- `components/player` has the folders `controls` and `words`

**Branch:** `feature/REL-8-player-module`

---

## 2026-12-30 — REL-7: Load and failure tests

- `deploy/load.sh` measures the production setup with k6 on 4 cores: 1,200 requests a second from memory without an error, 300 from the database. The results and what they mean are in `docs/TRAFFIC.md`
- Found: Traefik was killed at 1,200 requests a second with 128 MB. It has 256 MB and `GOMEMLIMIT` now
- Found: the library loaded every song page in advance, 24 page requests for one view. Now 4, because Cloudflare's free plan counts them
- `deploy/failures.sh`, also in CI: DeepL silent, R2 silent, and the backend off with a cache in front. Visitors notice nothing in all three
- The 90% target can only be measured on the real Cloudflare, at launch

**Branch:** `feature/REL-7-load-and-failure-tests`

---

## 2026-12-30 — REL-6: Fair limits and a clean stop

- Production: 20 requests a second for each visitor, 100 at once. Traefik takes the last address in `X-Forwarded-For`, trusts it only from the tunnel's address, and counts an IPv6 /64 as one visitor. Tested with faked headers
- Uploads have their own limit, 10 a minute, in the local stack. In production they stay closed
- Every container has a memory limit, measured under load first
- The longest allowed song needed 1.2 GB in the nlp-service, because all lines were one batch. Groups of 50 lines need half and take half the time
- On a stop the backend finishes open requests (20 s), and the nlp-service gives its song back to RabbitMQ
- A query may take 10 s, except in the dictionary import; 10 fixed connections; a request waits 5 s for one, then gets a 503 with `Retry-After`

**Branch:** `feature/REL-6-fair-limits`

---

## 2026-12-30 — REL-5: Publish, unpublish and a fresh library

- `POST /api/admin/songs/{id}/publish` and `/unpublish` replace the SQL command; the rules in `Song` decide, and a refusal is a 409 with the reason
- `LibraryCopies` owns the cache names, the lifetimes and the clearing: our memory first, then Cloudflare, repeated from the outbox every minute until it works
- Song answers have their own lifetime for Cloudflare (1 day, 7 days while we are down) and the tag `library`; the list has an `ETag`; a 404 is never kept, or a song would stay hidden for minutes after publishing
- A dictionary import runs as its own process, so it tells the backend through RabbitMQ (`dictionary.imported`)
- Tested with a fake Cloudflare. The real one needs a domain, a zone id and a token (OPS-4); without them nothing is sent

**Branch:** `feature/REL-5-publish-and-fresh-library`

---

## 2026-12-30 — REL-10: Sorted packages in the backend

- 21 classes moved: enums into `domain/model/enums`, port exceptions into `port/out/exception`, commands and results into `port/in/dto`, JPA repositories into `persistence/repository`, the error handler into `web/error`
- No behaviour changed. The two repositories became public, because Java has no rights for sub-packages; a test keeps them inside the persistence adapter
- Two more tests keep enums and ports sorted
- `domain/lrc` and the events at the top of the modules stay: splitting them would open what is hidden on purpose

**Branch:** `chore/REL-10-sorted-packages`

---

## 2026-12-30 — REL-4: Time limits and circuit breakers

- DeepL and R2 each have a circuit breaker (Resilience4j, only its core and metrics modules). After repeated failures calls fail at once, and a minute later one call tests the service again
- Every call has a time limit. DeepL also has one per song, R2 one per upload with all its retries
- R2 down: the upload gets a 503 with `Retry-After` within seconds, and nothing is saved. A wrong R2 key stays a 500, because waiting doesn't repair it
- A refused DeepL key or used-up characters don't open the breaker
- The DeepL setting is now `max-characters`: they don't come back each month. The log warns when 80% of our limit is used

**Branch:** `feature/REL-4-circuit-breakers`

---

## 2026-12-30 — OPS-1: Production setup

- `deploy/` holds the setup for the server, apart from the local stack: restart after a crash, limited logs, no open ports, no developer tools, no default passwords
- Traefik reads its routes from a file, so it doesn't need Docker's socket. `/api/admin` has no route until uploading needs a login
- The database volume is made by hand: not even `down -v` deletes it
- Every night restic saves the database, encrypted, into a private R2 bucket and keeps 14 days. A restore only writes into an empty database
- Measured with the full dictionary (132 MB): 7 seconds to save, 7 seconds to restore, on a PC with a local repository
- `deploy/test.sh` tries all of it with random secrets, also in CI. The backup to the real bucket is tried with the server (OPS-2)

**Branch:** `feature/OPS-1-production-setup`

---

## 2026-12-29 — REL-3: Stuck songs and huge pages

- A song without an answer for an hour becomes FAILED with a reason, and can be analysed again. A job looks every five minutes
- Each analysis has a run id that travels to the nlp-service and back. Without it, the late failure of an old run would have stopped the new one
- V9 stores the run and its start. Songs that are stuck already get one hour from the migration
- The backend and nlp images must be updated together: answers without a run id are ignored
- Library pages above 1,000 get a 400, and empty pages are no longer cached, so they can't push out real ones

**Branch:** `feature/REL-3-stuck-songs-huge-pages`

---

## 2026-12-29 — Plan: statistics without tracking people

- The admin will see listens, full listens, looked-up words and replayed lines, as totals per day
- The browser reports them, because cached songs never reach the backend
- "No tracking" in the spec now says what it means: no tracking of people. No account, guest id, IP address or exact time is stored
- Two tickets: STAT-1 counts, STAT-2 shows the numbers in the admin area

**Branch:** `docs/STAT-statistics-plan`

---

## 2026-12-29 — REL-2: A safer local stack

- Traefik listens on `127.0.0.1` only, like the other services
- Two database users: the owner runs the migrations, the app signs in as `lyricsync_app` and only reads and writes rows. A Flyway callback creates or updates this user at every start, so an older database needs no manual step
- The database tests run as the restricted user too, so a missing right fails a test. This found one at once: Spring Modulith wanted to create its own schema at every start; switched off, V7 does it
- A trap on the way: Flyway doesn't fill in a placeholder right after a `$`, so the first version set a wrong password
- The backend image installs repaired system packages in every build, and the nlp image no longer contains `pip` with its old packages. What stays open is listed in the reliability plan
- Not covered: the backend still knows the owner's password, because it runs the migrations itself. OPS-1 can move them into a step of their own

**Branch:** `feature/REL-2-safer-local-stack`

---

## 2026-12-29 — REL-1: Lyrics file module

- `LrcReader` turns an `.lrc` file or pasted text into timed lines, or lists every mistake. Decoder, parser and validator are hidden behind it in `domain.lrc`, so the upload no longer has to know their order
- Lyrics over 200 KB and lines over 500 characters are refused before anything looks at the content. The nlp-service has the same line limit
- Tags like `[ti:…]` are read by hand and only at the start of a line. The old search pattern started again at every `[`: a line of 200,000 unusual characters ran into the 2-second limit of the new test, now it takes milliseconds
- Mistakes in the lyrics are listed together with the other wrong fields, also when the file can't be read
- The message that asks for an analysis has its own small class, so one use case doesn't call another

**Branch:** `feature/REL-1-lyrics-file-module`

---

## 2026-12-29 — REL-9: Cleanup from the code review

- A change in `compose.yaml` now runs the end-to-end tests, and the web deploy waits for them
- Dependabot also watches the web app (npm) and the nlp-service (uv). spaCy stays on its minor version, because the German model is built for it
- `spring.jpa.open-in-view` is off: a request gives its database connection back when the service is done
- Two uploads with the same new artist or title at the same moment both succeed: the second one is saved once more in a new transaction and gets the next free slug
- Comments that pointed to nothing now give the reason
- A shaky phone test showed a real bug: while a page rises in, the mini player jumps about 100 px, because the moving page becomes its reference. The test waits now; the fix is in REL-8

**Branch:** `chore/REL-9-cleanup`

---

## 2026-12-29 — REL-8, first part: The player stays in place

- When a song page opened, the player jumped about 100 px, on phones and on PCs. The rising page had a transform, and that makes it the reference for everything fixed inside it
- The player and the hints above it now sit next to the page, still inside `<main>`. A test records every position from the first frame; there must be only one

**Branch:** `feature/REL-8-player-in-place`

---

## 2026-12-29 — DOC-R.1: Reliability and login plan

- New sprint before accounts, for one small server: caching at Cloudflare, rate limits in three layers, circuit breakers, publishing, and fixes from a code review. Nine tickets in `docs/RELIABILITY_PLAN.md`
- ADR-0013: the server is reachable only through a Cloudflare Tunnel. ADR-0011: Cloudflare keeps songs for a day and deletes them on request; still no Redis with one backend copy
- Login: Google moves from after launch into Sprint 5, next to email and password. One email is one account, a login lasts until 25 days pass without a visit (ADR-0014, spec 7.8)
- Three learning features planned: word forms, Fill the gap (typed, forgiving about ä, ö, ü and ß) and Grammar focus. The dictionary file has a plural for 87% of nouns and all three verb forms for 99% of verbs; the analysis got the case right for 51 of 55 words
- The plan reviewed once more: 15 gaps closed, for example two tabs renewing a login, no account locking, tested backups. The server comes before the launch, private at first (OPS-1 to OPS-4)
- README, spec and architecture page now describe what is built: Sprints 1 to 4, the web app on Workers, and `/analyze` for tests

**Branch:** `docs/DOC-R.1-reliability-plan`

---

## 2026-12-28 — FE-4.8: Word tokens and word card

- Every word in the lyrics is a button. Nouns have their gender's colour with the m, f or n marker, and the song header explains them
- The word card shows the word as sung, the lemma with its article, the word type and up to three meanings: a popover on tablet and PC, a bottom sheet on phones. Opening it pauses the song; Replay line plays the line once and stops at its end
- Phone: press and hold a word for 500 ms, while a tap still plays from the line. PC: click. Keyboard and screen readers: the word's button. The press-and-hold hint shows for 7 s until it's dismissed or used
- Guest lookup limit: 5 words a day, counted in the browser. A word counts once a day, and a word without a meaning doesn't count
- Punctuation stays in one group with its word, otherwise a comma could start a new row
- Found by the browser tests: lifting the finger after a hold counted as a tap on the backdrop and closed the card at once
- Sign up and Log in are placeholder pages until FE-5.6. Still open: Save to review (FE-5.6) and the legend's link to Settings, which doesn't exist yet

**Branch:** `feature/FE-4.8-word-card`

---

## 2026-12-28 — BE-4.7: Words and meanings in the song API

- `GET /api/songs/{slug}` returns each line's tokens with their place in the line, lemma, word type, gender, split-verb partner and up to three meanings, so opening a word card needs no request (ADR-0010). `coverUrl` is there too, null for generated artwork
- Two more queries for a whole song, however many words it has: its tokens, and the entries behind them through `WordMeanings`, the dictionary module's second public API. The result is cached like before
- The word type comes from the dictionary entry, not from the analysis. Only nouns have a gender: spaCy gives "der" and "schöne" one too
- The `ETag` now also depends on the content. With the version alone, browsers that knew a song would have been told "not modified" and never seen the new words, nor new meanings after a dictionary import
- A contract test compares the whole JSON, field by field

**Branch:** `feature/BE-4.7-song-tokens`

---

## 2026-12-28 — BE-4.6: DeepL line translations

- When a song's analysis comes back, its lines are translated to English through `TranslationPort` (DeepL API Free) and saved in `contextual_translation`. The whole song goes along as context, which DeepL doesn't count
- A line is paid for once: a repeated chorus is sent once, a line that has a translation is never sent again, and the translations are saved before the tokens, so a retry after a database problem doesn't pay again
- Quota guard: before sending, the backend asks DeepL's `/v2/usage` and sends nothing that would go over 500,000 characters a month. It only uses the free plan's address
- No key, no quota or no connection: the song is READY_FOR_REVIEW without translations and the log says why
- Changed from BE-4.4, agreed with the owner: a song that is READY_FOR_REVIEW can be analysed again, to fill in missing translations or to link its words after a dictionary import. Published songs stay locked
- For Sprint 6: analysing again replaces the tokens, so it will have to keep the admin's own fixes

**Branch:** `feature/BE-4.6-line-translations`

---

## 2026-12-28 — BE-4.5: Token linking to dictionary entries

- After the analysis, every token is linked to its dictionary entry (`dictionary_entry_id`, V8) or marked UNMATCHED for the admin. The catalog asks through `WordLinker`, the dictionary module's first public API; a whole song takes two queries
- Order: the spelling with the same word type, then the lemma with the same type, then the spelling with any type. Between equal spellings the sentence's gender decides (der or die See), then the lemma, then the entry with more meanings
- The entry's lemma and gender replace spaCy's guess, so wrong lemmas like "könnteen" are gone. A diminutive stays neuter: das Röslein, from die Rose
- Split verbs link to the whole verb on both halves, also when the guessed lemma is wrong (`lachst … aus` → auslachen). If the dictionary has no such verb, they are two words again: weht … weg, or "ist still", which was never a verb
- Measured with the full dictionary: 345 of the 350 words in 58 lyric lines are linked; missing are goldnen, blühn, Städtele and the dialect "i" (twice). On 20 new lines with the answers written first, 98 of 101 checked words were right, before fixing two causes of the misses
- Fixed in the import: every pronoun had all the others as its forms (mich led to er), because Wiktionary shows one table on all their pages. A dictionary imported before this needs the import again; ids stay
- Fixed in the nlp-service: "weißt" is wissen, not weißen

**Branch:** `feature/BE-4.5-token-linking`

---

## 2026-12-28 — BE-4.4: Ingestion pipeline over RabbitMQ

- An upload is now PROCESSING: the song and its `SongIngested` event are saved in one transaction (Spring Modulith's outbox), sent to the nlp-service, and the tokens come back into `catalog.token` (V7), which makes the song READY_FOR_REVIEW
- Analysing again replaces a song's tokens; duplicate or late results are ignored
- Before saving, every token is checked against its line: the text must be exactly where the token says
- Failures end in FAILED with a reason: a song the nlp-service can't read, one that crashes it three times (quorum queue delivery limit), or a result that doesn't fit the song. A copy of the message stays in `ingestion.dead-letters` for 14 days
- Added beyond the ticket: `GET /api/admin/songs/{id}` and `POST /api/admin/songs/{id}/analyze` (try again, also for songs uploaded before this)
- RabbitMQ down during an upload: still 201, the message is sent when it returns. Checked with the real nlp-service and a RabbitMQ restart
- The end-to-end CI job now runs the nlp-service too, so the seeded song goes through the whole chain

**Branch:** `feature/BE-4.4-ingestion-pipeline`

---

## 2026-12-28 — BE-4.3: Dictionary module and Wiktionary import

- New `dictionary` module with its own schema (V6): entries (lemma, part of speech, gender, meanings) and forms (every spelling that leads to an entry, with the grammar that always holds for it)
- Lemma, part of speech and gender identify an entry, so das, der and die Band stay apart. A noun with several genders gets the one Wiktionary names first
- One-off job: `--app.dictionary.import-file=…`. It streams the file, merges through temporary tables in one transaction, and ends the application; a failed import leaves the old dictionary
- Re-importing keeps every id (saved words will point at them) and leaves entries written by hand alone
- Full German extract: 90,589 entries and 484,369 forms in about 80 seconds with a 256 MB heap; about 125 MB in Postgres; a lookup takes 0.2 ms
- 255 of the 258 different words in 58 lyric lines are found; missing: Städtele, blühn, goldnen
- Found only by running the real job and the real file: the process never ended (a scheduler thread), "am" and "im" had lost their meaning, "Tore" also led to der Tor (fool), and abbreviations became forms of their first word
- kaikki.org will remove the per-language files; the import also reads the extract of the whole Wiktionary

**Branch:** `feature/BE-4.3-dictionary-import`

---

## 2026-12-22 — NLP-4.2: Token offsets, separable verbs and morphology

- Tokens now carry start and end offsets, morphology, the partner token's index and the separable lemma (`rufe … an` → `anrufen`, on both halves)
- Offsets count UTF-16 units like Java and JavaScript; Python counts an emoji as one character, they count two
- Contractions: an attached "es" is split off (`geht's` → `geht` + `'s`), and typographic apostrophes are read as straight ones; both make the model analyse the whole line better
- Separable verbs: commands that spaCy takes for nouns (`Ruf mich an`) become verbs, a second prefix goes to its own verb (`steh auf und geh weg`), and dropped endings get a real infinitive (`stehn` → `stehen`)
- Quality on 40 unseen lines, expected answers fixed first: 35 right, plain spaCy 21, no false pairs. Kept as a test
- For BE-4.5: the separable lemma is a best guess, so the linker should also try prefix + the verb's dictionary entry (`lachst … aus` gives a wrong lemma)

**Branch:** `feature/NLP-4.2-token-details`

---

## 2026-11-23 — NLP-4.1: nlp-service scaffold

- `nlp-service/`: FastAPI + spaCy `de_core_news_md` 3.8.0; `POST /analyze` (lines → word tokens with lemma and part of speech) and `GET /health`; the model loads once at startup
- Managed with uv (`uv.lock`) and linted with Ruff; the model comes from spaCy's GitHub release, pinned by URL and hash, because spaCy's models aren't published on PyPI
- 10 tests against the real model; breaking the punctuation filter and the line limit on purpose makes them fail
- Dockerfile (multi-stage, non-root, healthcheck); compose service in the `app` profile with no Traefik route, on 127.0.0.1:8001 for its docs
- CI: lint, format and tests; image build, start-up check, Trivy scan, push to GHCR from `main`. The backend end-to-end job starts only the services it needs, since nothing calls nlp until BE-4.4
- PROJECT_SPEC: the cost section still said the web app is self-hosted on the VPS; it runs on Workers (ADR-0012)

**Branch:** `feature/NLP-4.1-nlp-service-scaffold`

---

## 2026-11-23 — FE-3.7: Mini player timeline and play from a line

- Phone mini player grows to 76 px with the wave timeline along its bottom edge (no times); its 44 px touch area reaches into the gap above the tab bar, the play button sits on top
- Playing from a line: exact start, plays if paused, the loop moves to that line, auto-scroll follows again. The loop ref is set immediately, so the per-frame loop check never bounces back to the old line
- `lineClickPlays`, tested: a touch plays from anywhere on a line; a mouse only from the empty space and the translation, since a click on a word is kept for the word card (FE-4.8)
- ▶ "Play from: …" in a fixed left column: on PC on hover, focus and the active line, faint plum hover background; on phones only for screen readers
- Translations off: a tap on a line's words shows that line's translation until the song moves on
- Phone Playwright project now has touch, so tests really tap; 7 new browser tests (jump by keyboard, phone tap, PC word vs. translation vs. ▶, loop follows, scrolling doesn't seek, mini timeline seeks, translation reveal)
- Two older tests clicked before hydration finished under load; they now wait for loaded content, and assertions wait up to 10 s

**Branch:** `feature/FE-3.7-mini-timeline-line-play`

---

## 2026-11-23 — DOC-3.8: Player interactions and the guest lookup limit

- From using the player on a phone: the timeline was only in the sheet, and a learner couldn't jump to a line to hear it again. Decided in a design interview (5 rounds)
- Mini player: 76 px with the wave timeline along its bottom edge, seekable (44 px touch area)
- Playing from a line jumps to its exact start and plays; the loop follows; auto-scroll resumes. Scrolling never changes the time
- One table in DESIGN.md → Lyric line: phone tap = play from the line, press and hold (500 ms) = word card; PC ▶ / translation / empty space = play, click a word = card; buttons for keyboard and screen readers
- Hint toast variant (7 s, shown until dismissed or used, remembered per person, across devices for learners): "Press and hold a word to see what it means."
- Guest lookup limit: 5 word lookups a day, counted in the browser; line translations stay free. PRODUCT.md principle 5 changed accordingly; the sign-up prompt offers Sign up or Log in, and the started action completes after either
- GLOSSARY.md: Word lookup, Guest lookup limit. "Tap a word" wording replaced with "look up", since a tap on a phone now plays from the line
- New ticket FE-3.7 (#57); FE-4.8, FE-5.6 and BE-5.3 (`hints_seen`) extended

**Branch:** `docs/DOC-3.8-player-interactions`

---

## 2026-11-23 — FE-3.6: Songs list and the first end-to-end test against the backend

- Library: level tabs (All, A1–B2; arrow keys), a 2/3/4/5-column grid of song cards (cover, title, level badge, no artist), staggered fade-in, "Show more songs", skeleton, empty state per level, "Try again" on errors; `/songs` redirects to the Library
- Generated artwork, tested: the slug's hash picks two palette colours, an angle and one of six shapes, drawn as SVG on night. Every song uses it until covers can be uploaded (Sprint 6)
- Song header: 280 px cover beside the title on desktop; on phones a large cover that shrinks and fades into a compact header with a 40 px thumbnail as you scroll; the ambient glow in the artwork's main colour behind it
- Bug from FE-3.3 found: Vite's `/api` proxy never worked, because the Cloudflare plugin answers every request in the Worker first. A small `edge-routing` Vite plugin registered before it now forwards `/api` and `/media` in dev and preview, like the edge does in production
- `e2e/seed.mjs`: generates a silent MP3 (frame headers plus zeros), ingests it through the real admin API, publishes it in SQL (no publish endpoint until Sprint 6) and restarts the backend, because the SQL skips the event that clears its caches
- `e2e/backend.spec.ts`: Library → song → lyrics light up, against the compose stack with no mocks; CI runs it in a new job that builds the backend image from the PR
- Playwright uses 2 workers: with 4 next to the compose stack, pages hydrated too slowly for the tests' timeouts

**Branch:** `feature/FE-3.6-songs-list`

---

## 2026-11-23 — FE-3.5: Player controls

- Logic first, tested: time formatting, spoken time for screen readers, keyboard seeking (±5 s, Home/End), speeds 1 / 0.85 / 0.75, the loop rule, and the sine-wave path
- Play button: play and pause are two four-point outlines, so Motion morphs the shape with `spring-soft`; the glow fades in on two opacity layers and breathes at 2.4 s while playing; with reduced motion the icon fades and the glow is static
- Wave timeline: drawn on animation frames straight into the SVG; the amplitude eases 3 px ↔ 0 over `duration-slow`, so the wave flattens on pause; `role="slider"` with spoken time; click, drag and keys seek
- Player bar (88 px, blurred dusk) on tablet and desktop; on phones a mini player pill above the tab bar that opens a sheet (Motion, not a new dependency); Escape closes it and focus returns
- Loop: loops the line playing when pressed, marked with an icon (not colour alone); seeking out of it ends the loop. Speed keeps the pitch (`preservesPitch`)
- Space plays and pauses anywhere on the song page unless a control has focus; Space no longer counts as scrolling
- React Compiler lint forbids writing to a hook argument, so writes to the `<audio>` element live in two plain helpers
- Test fixes: the audio mock now answers Range requests (without them a browser can't seek into unloaded audio); the phone tests wait for the sheet to settle before measuring
- Product fix found by a 1-in-100 failure: line sync and loop also run on `timeupdate`, because animation frames slow down on busy devices and stop in background tabs
- The player lives on the song page for now; keeping a song playing across pages is its own ticket

**Branch:** `feature/FE-3.5-player-controls`

---

## 2026-11-23 — FE-3.4: Synced lyrics player

- `findLineAt`: binary search for the line being sung, test-first; a line covers [start, end), gaps and the time after the last line have no active line
- `useLineSync` reads `currentTime` on every animation frame while playing and writes the line's progress into a CSS variable, so React re-renders only when the line changes
- The singing line: Lyric → Lyric Active and muted → ink over `duration-standard`; the karaoke underline is a background on the inline text, so on wrapped lines it fills row after row
- Auto-scroll keeps the active line at 40 % of the viewport (Motion, `duration-slow`, ease-out; a jump with reduced motion); wheel, touch or scroll keys hand control to the learner, "Back to the song" takes it back
- Song page `/songs/[slug]`, fetched in the browser; skeleton while loading, 404 page for a missing song, "Try again" only for failures a retry can fix
- Component names follow GLOSSARY.md (`Line`, `LineView`) rather than the issue's `LyricLine`
- Browser tests play a generated silent WAV against a mocked API; CI runs them against the built Worker (`vite preview`), since dev-mode first compiles reload the page
- Flaky-test lesson: the audio may start seconds after the click while loading, so the test waits for `currentTime > 0` before timing lines

**Branch:** `feature/FE-3.4-synced-lyrics-player`

---

## 2026-11-23 — FE-3.3: Next.js on Workers scaffold

- `web/` created with `create-vinext-app` for Cloudflare Workers (Worker `lyricsync-web`), all caches and image optimisation off; every package pinned
- Current vinext configures Workers in `cloudflare.config.ts` and deploys with `vinext-cloudflare deploy`, not `wrangler.jsonc`; recorded in ADR-0012
- DESIGN.md tokens in Tailwind v4 `@theme` (Tailwind's default palette removed); a test checks each colour, radius and spacing step against the DESIGN.md frontmatter
- Fonts self-hosted with `@fontsource-variable` (vinext's `next/font` would load from Google, against ADR-0010)
- App shell: sidebar 264 px, collapsed 72 px on tablets, tab bar on phones, page fade-and-rise, skip link, 404
- TanStack Query: published songs never go stale in a session (ADR-0011)
- Tests: 36 Vitest, 10 Playwright (390 px and 1440 px: navigation, no sideways scroll, keyboard, 44 px targets, night background, 404)
- CI: web job on `web/**` and DESIGN.md; deploy job from `main` waits for the `CLOUDFLARE_API_TOKEN` and `CLOUDFLARE_ACCOUNT_ID` secrets
- Local Node had to go to 26: Cloudflare's config loader needs 22.18+, `cf` 22.23+
- The sample `/api/hello` route was removed: on our domain `/api` belongs to the backend

**Branch:** `feature/FE-3.3-web-scaffold`

---

## 2026-11-23 — DOC-3.7b: Design system fixes from the skill tests

- Testing the local `lyricsync-design` skill (3 requests, with and without the skill) surfaced six gaps in DESIGN.md
- `spring-soft` damping 30 → 35: damping ratio 0.87 overshot by about 0.4 %, against our own No-Bounce rule; 1.01 settles exactly
- `hairline`, `hairline-strong` and `error` are now frontmatter tokens, not only prose; card hover uses `hairline-strong`
- Cover alt text empty inside links that already show the title, so screen readers don't read it twice
- 404 songs go to the 404 page instead of "Try again"; guests get their own vocabulary empty state

**Branch:** `docs/DOC-3.7b-design-fixes`

---

## 2026-11-23 — DOC-3.7: Design docs

- Design interview before any frontend code: onboarding, home, song page, colours, fonts, motion
- `PRODUCT.md`: learners, reasons, voice, the four-step onboarding (name, level, why German, daily minutes)
- `DESIGN.md` (DESIGN.md format, tokens in the frontmatter): the owner's palette kept, with two lighter tints and a `dusk` frame colour so every text colour passes WCAG AA; der/die/das colours with mandatory `m`/`f`/`n` markers (die and das look alike under deuteranopia); self-hosted Plus Jakarta Sans, Inter and JetBrains Mono (GDPR); motion tokens and signature motions (morphing play button, sine-wave timeline that flattens on pause, the singing line)
- `docs/FRONTEND_ROADMAP.md`: every frontend ticket from Sprint 3 to launch, with its design focus
- Glossary: Cover, Display name, Onboarding, Learning reason; Daily goal chosen as minutes
- Spec: onboarding flow, `coverUrl`, `cover_key` + `cover_note`, learner `display_name` + `learning_reasons`
- ui-ux-pro-max's data recommends claymorphism and country flags for language apps; DESIGN.md rejects that look on purpose

**Branch:** `docs/DOC-3.7-design`

---

## 2026-11-22 — BE-3.1: R2 audio storage

- `R2AudioStorageAdapter` behind the existing `AudioStoragePort`: AWS SDK v2 S3 client against R2's S3 API (`region=auto`, path-style, JDK HTTP client; Netty and Apache excluded)
- Objects stored as `audio/<sha256>.mp3` with `Content-Type: audio/mpeg` and `Cache-Control: public, max-age=31536000, immutable`; a known hash isn't uploaded again
- Newer SDKs send CRC checksums by default that R2 rejects; checksums only "when required"
- `STORAGE_TYPE=local|r2` chooses the adapter; locally the backend serves `/media/**` with the same cache header and range requests (206), routed by Traefik
- Tests: S3Mock (Adobe) in a Testcontainer instead of MinIO, which stopped publishing images in 2025; the Docker mirror on the dev PC returned 502 for it
- R2 itself still has to be enabled in the Cloudflare dashboard (the API answers "Please enable R2"), so real R2 is tried once the owner has done that

**Branch:** `feature/BE-3.1-r2-audio-storage`

---

## 2026-11-22 — BE-3.2: Public song API with caching

- `GET /api/songs?level=&page=` (published only, by title, 20 per page) and `GET /api/songs/{slug}` (lines + `audioUrl`)
- A separate read port, `PublishedSongQueryPort`: the list is one JPQL query joined with the artist, without loading lines
- `ETag: "v<version>"` and `Cache-Control: public, max-age=60, stale-while-revalidate=600`; Spring answers 304 on a matching `If-None-Match`
- Spring Cache + Caffeine (new dependencies, approved): `publishedSongs` and `publishedSongPages`, at most 500 entries, 10 min as a safety net; "not found" isn't cached
- `SongPublished`, `SongUnpublished`, `SongReanalysed` in the catalog API package; caches are emptied after the commit (`@TransactionalEventListener`) so a reader can't put an old row back in between
- Hit and miss counts in Prometheus (`cache_gets_total`)
- Proven with a spy on the query port: the second read doesn't reach the database; removing `@Cacheable` makes exactly those tests fail
- A slug that can't exist (`Das Model!`) is a 404, an unknown level a 400, both as problem+json

**Branch:** `feature/BE-3.2-public-song-api`

---

## 2026-11-22 — BE-2.8: Ingestion hardening

- Use case behind an input port (`IngestSongUseCase` interface, `IngestSongService` implementation); command and result moved to `application/port/in`
- `POST /api/admin/songs` (the spec's route; was `/api/content/admin/songs`): 201 with a `SongResponse` DTO and a relative `Location` header, no more domain records on the wire
- Bean Validation on the form (required fields, lengths matching the columns, level, positive duration); a request without audio used to be a NullPointerException
- One `@RestControllerAdvice`, everything as problem+json: 400 lists every bad field, 413 over 20 MB, 422 lists every problem in the file, 500 logs the error and shows nothing internal
- `AudioStorageException` moved into the storage port; the web adapter may not import the storage adapter (the BE-2.5 architecture test would have failed)
- Only MP3, decided by the first bytes (ID3 tag or a Layer III frame), not by file name or Content-Type; AAC with the same sync bits is rejected
- Audio stored first, then artist + song in one transaction; if that fails, the audio is deleted again, but only if this upload wrote it (content-hash files can be shared). End-to-end test with a real slug clash
- Tried on the stack: 201, 422 for a WAV named .mp3, 400, 413 in 60 ms from inside the Docker network
- Broke / learned: German titles looked broken twice ("M�nnlein"); the database held correct UTF-8. Windows curl sent the command-line text in the ANSI code page, and Python printed to the console in it. Checked at byte level before calling it a bug

**Branch:** `feature/BE-2.8-ingestion-hardening`

---

## 2026-11-22 — BE-2.7: Song lifecycle and catalog schema

- Four migrations: V2 moves the tables into a `catalog` schema with singular names, V3 makes artist names unique ignoring case (existing duplicates merged), V4 renames the audio column to `audio_key`, V5 adds status, slug, version, license note, failure reason and publish date
- Every migration backfills existing rows; `CatalogMigrationsKeepExistingDataTest` fills a V1 database and runs the rest over it
- `Song` checks its invariants in the constructor (title, license note, at least one line, line order and times, failure reason only when FAILED, publish date and level when PUBLISHED); status changes are methods that return a new Song
- New uploads are DRAFT, not PROCESSING: nothing analyses songs until BE-4.4
- Slugs from titles (`Hänschen klein` → `haenschen-klein`, then `-2`, `-3`); audio stored under its SHA-256; `version` is JPA's optimistic lock and the future ETag
- License types now match ADR-0008 (`cc_by_sa` added; `original` → `own_recording`, `licensed` → `written_permission`); a license note is required
- The same rules are database constraints; each negative schema test checks the named constraint, so it can't pass because of a different error
- Broke / learned: Python's `write_text` on Windows writes the ANSI code page, not UTF-8; two comments came out as invalid bytes and javac flagged them

**Branch:** `feature/BE-2.7-song-lifecycle`

---

## 2026-11-22 — BE-2.6: LRC parser fixes

- `[offset:+N]` now shows lyrics N ms sooner, as in the LRC convention; it was applied the wrong way round
- Only timestamps at the start of a line are line times; a `[mm:ss]` later in the line, and enhanced LRC `<mm:ss.xx>` word tags, are word timings and get dropped, so "Sie ist ein [00:12]Model" keeps all its words
- UTF-8 BOM stripped before parsing. It used to slip through only because the old regex searched the whole line; with anchored timestamps it would have silently removed the first line
- Non-numeric offset (`[offset:abc]`) is a file-level validation error (422) instead of a `NumberFormatException` (500)
- Validator rejects a line that doesn't end after it starts (e.g. the last line starting exactly at the end of the track)
- Broke / learned: the BE-1.1 entry lists word tags and BOM as handled, but no test covered them, and the word tags weren't stripped. Every fix here starts with a failing test

**Branch:** `fix/BE-2.6-lrc-parser-fixes`

---

## 2026-11-22 — BE-2.5: Architecture guard tests

- `ModularityTest`: `ApplicationModules.verify()` plus a check that the catalog module is found at all, so verify can't pass on zero modules; writes module docs to `target/spring-modulith-docs`
- `HexagonalArchitectureTest` (restores the lost ArchUnit test): domain depends only on the JDK and itself; application doesn't know adapters or config; inbound and outbound adapters stay apart; entities and controllers stay in their adapters
- Rules apply to every module by package pattern, so dictionary and learning get them for free
- Each rule was proven red with a throwaway violation (Spring and Lombok in the domain, controller → persistence adapter, cross-module call) before committing
- Broke / learned: Lombok annotations are gone after compiling; ArchUnit only sees Lombok through `@lombok.Generated`, now pinned on in `lombok.config` instead of relying on the default
- ArchUnit comes in through Spring Modulith, so no new dependency

**Branch:** `chore/BE-2.5-architecture-guard`

---

## 2026-11-21 — OPS-2.4: Local stack with Docker Compose

- Root `compose.yaml`: Postgres + RabbitMQ by default, Traefik + backend in the `app` profile; DB and broker ports bound to 127.0.0.1 only
- `./mvnw spring-boot:run` starts the infra from the same file via Spring Boot's Docker Compose support
- Actuator: health with readiness/liveness probes, Prometheus metrics tagged `application=lyricsync-backend`; only health, info and prometheus are exposed, and Traefik doesn't route `/actuator`
- springdoc 3.2.0 (built against Boot 4.1.2): Swagger UI at `/swagger-ui.html`
- JSON logs (ECS) in the container through Spring Boot's structured logging, plain text in the IDE
- Shared `TestcontainersConfiguration` for full-context tests; `OperationalEndpointsTest` written first, red → green
- Database renamed `content_ingestion` → `lyricsync`; image gets a writable `/data/audio` for the non-root user

**Branch:** `chore/OPS-2.4-local-stack`
---

## 2026-11-21 — DOC-2.9: Caching strategy

- ADR-0011: cache shared, rarely changing data close to the learner; never cache one learner's data on the server
- Audio switches from presigned URLs to public, content-hashed CDN URLs (`immutable`, one year): a new signature per request would have made the browser download the same MP3 again every visit (ADR-0005 amended)
- Song JSON: TanStack Query + `ETag` + CDN + Caffeine, cleared by publish/re-analyse events; learner data `private, no-store`
- No Redis (single backend instance) and no Hibernate second-level cache
- Spec (new section 7.7, API, data model) and architecture (caching section + diagram) updated

**Branch:** `docs/DOC-2.9-caching`

---

## 2026-11-21 — OPS-2.3b: Keep Dependabot on Java 21 base images

- Dependabot's first run proposed `eclipse-temurin` 21 → 24; closed it and ignored major updates for the base image, so only Java 21 patches come through
- Merged its other two PRs: `actions/setup-java` 6.3.0 and the Maven wrapper 3.10.1

**Branch:** `fix/OPS-2.3b-dependabot-java21`

---

## 2026-11-21 — OPS-2.3: CI with GitHub Actions

- PRs run `./mvnw verify` with Testcontainers on Temurin 21; a "CI result" gate job always reports, so branch protection can require it without blocking docs-only PRs
- Every backend PR builds the image and runs a Trivy gate on fixable CRITICALs; on `main` the report goes to the Security tab and the image is pushed to GHCR (`sha-<short>`, `main`)
- Layered, non-root Dockerfile (moved here from OPS-2.4)
- Actions pinned by commit SHA (trivy-action tags were hijacked earlier this year); Dependabot keeps them current
- Broke / learned: the `/mvnw text eol=lf` rule was anchored to the old repo root, so after the move `mvnw` came out with CRLF and without the executable bit
- The image gate's first run blocked 4 CRITICAL CVEs in `tomcat-embed-core` 11.0.24; Spring Boot 4.1.1 → 4.1.2 brings Tomcat 11.0.27

**Branch:** `chore/OPS-2.3-ci`

---

## 2026-11-21 — DOC-2.2: Docs v2

- `GLOSSARY.md`: one vocabulary for code, tests and docs (Song, Line, Token, Saved word, Sighting, Learner vs Account …)
- Ten ADRs in `docs/adr/`: monorepo, modular monolith + identity + nlp, Compose before k3s, FSRS, R2, own identity service, Traefik, license policy, account vs learner, no external calls at runtime
- `docs/PROJECT_SPEC.md` v2 and `docs/ARCHITECTURE.md` with Mermaid diagrams (context, apps, modules, ingestion, review, deployment)
- DEVLOG moved to `docs/`; README added

**Branch:** `docs/DOC-2.2-docs-v2`

---

## 2026-11-21 — OPS-2.1: Monorepo layout and Spring Modulith backend

- Repo root is now the whole project; the service lives in `backend/`, history kept (`git log --follow` works)
- Package `de.anashabib.content_ingestion` → `de.anashabib.lyricsync`, existing code is the `catalog` module
- Spring Modulith 2.1.3 added (matches Boot 4.1); artifact renamed `lyricsync-backend`; staying on Java 21
- Dropped the unused Spring Data JDBC starter (it was trying to claim the JPA repositories)
- Tests run inside `maven:3.9-eclipse-temurin-21`: the antivirus on the dev PC breaks host Java → Docker connections

**Branch:** `chore/OPS-2.1-monorepo`

---

## 2026-11-21 — BE-1.6: Admin song ingestion endpoint

- `IngestSongUseCase` chains decode → parse → validate, then stores audio, finds or creates the artist, saves the song
- Validation fails before any I/O, so a bad file never writes audio or rows
- `IngestResult` is sealed (Success / ValidationFailure), so the controller's switch covers both outcomes
- `POST /api/content/admin/songs` (multipart): 201 with the song, 422 with line errors
- Upload limit raised to 20 MB (Spring's 1 MB default rejected real MP3s); `app.storage` moved out of the `spring:` block so the context starts
- Known gaps, picked up in Sprint 2: no input validation, no error handler, no auth, not transactional

**Branch:** `feature/BE-1.6-song-ingestion-endpoint`

---

## 2026-09-24 — BE-1.5: Song Aggregate Persistence Adapters

**Built:**
- JPA Entities (`SongEntity`, `SongLineEntity`, `ArtistEntity`) utilizing `CascadeType.ALL` and orphan removal for complete lifecycle management of song lines.
- Custom JPA attribute converters (`LicenseTypeConverter`, `SyncGranularityConverter`) to map domain enums to PostgreSQL string columns.
- Hexagonal Architecture out-ports (`SongPersistenceAdapter`, `ArtistPersistenceAdapter`) and mapping layers to strictly isolate the core domain from the database infrastructure.
- Comprehensive integration test suites (`SongPersistenceAdapterTest`, `ArtistPersistenceAdapterTest`) utilizing `@DataJpaTest` and Testcontainers.

**Decided:**
- Completely disable Hibernate's auto-schema generation in tests (`spring.jpa.hibernate.ddl-auto=none`) to ensure tests strictly validate against the actual Flyway database schema.
- Maintain strict separation between database entities and core domain models, utilizing mappers to prevent JPA annotations from leaking into the domain layer.

**Broke / learned:**
- Hibernate's write-behind optimization delays `INSERT` statements for entities with pre-assigned UUIDs. Combined with the automatic transaction rollback of `@DataJpaTest`, this causes database-level constraint violations to fail silently. You must forcefully trigger `jpaRepository.flush()` in tests to actually execute the SQL and catch `DataIntegrityViolationException`s.

**Branch:** `feature/BE-1.5-persistence-adapter`
## 2026-09-23 — BE-1.4: Database Infrastructure and Baseline Schema

**Built:**
- Local PostgreSQL 16 infrastructure via `docker-compose.yml`.
- Flyway baseline migration (`V1__catalog_schema.sql`) establishing tables and constraints for `languages`, `artists`, `songs`, and `song_lines`.
- Testcontainers 2.0.5 integration for automated ephemeral integration testing.
- `FlywayMigrationIntegrationTest` and updated `ContentIngestionApplicationTests` to verify database connectivity.

**Decided:**
- Apply strict relational constraints and cascading rules at the database schema level before implementing JPA entities.

**Broke / learned:**
- Testcontainers 2.0 introduced major breaking changes, requiring the `testcontainers-` prefix in Maven artifact IDs and removing generic types (`<?>`) from `@Container` declarations.

**Branch:** `feature/BE-1.4-catalog-schema`

---

## 2026-09-23 — BE-1.3: Domain Validation for LRC Parsing

**Built:**
- `LrcValidator` within the `domain.validation` package to enforce strict business rules.
- Validation logic to guarantee chronological timestamp ordering, prevent overlapping timestamps, and reject empty lyric lines.

**Decided:**
- Keep validation strictly isolated in the pure domain layer using strict TDD (JUnit 5 + AssertJ) to guarantee model integrity before data ever hits the persistence layer.

**Broke / learned:**
- *(none)*

**Branch:** `feature/BE-1.3-lrc-validation`

---

## 2026-09-22 — BE-1.2: Encoding Normalization (Latin-1 to UTF-8)

**Built:**
- `LrcTextDecoder` to transcode raw byte arrays into clean `UTF-8` Strings.
- `DetectedEncoding` and `DecodedText` models to preserve encoding context.
- Domain-specific `UndecodableTextException` for completely unreadable files.

**Decided:**
- Detection strictly attempts `UTF-8` first. Because `UTF-8` multi-byte sequences follow strict mathematical rules, wrong guesses reliably crash (`CharacterCodingException`). If it crashes, it safely falls back to `Windows-1252` (a superset of Latin-1).
- Left BOM stripping to `LrcParser` to avoid duplicating the same logic across two layers.

**Broke / learned:**
- _(none)_

**Branch:** `feature/BE-1.2-lrc-encoding`

---

## 2026-09-21 — BE-1.1: LrcParser completed

- `[offset:±ms]` applied to every timestamp, clamped at zero
- Repeated timestamps on one line expanded into separate lines
- Lines sorted by start time after expansion
- Empty-text timestamps flagged as instrumental
- `end_ms` derived per line — next line's start, or track duration for the last line
- Enhanced LRC inline word tags stripped from line text
- BOM / CRLF / trailing whitespace handled

**Branch:** `feature/BE-1.1-lrc-parser`

---

## 2026-09-20 — BE-1.1: LrcParser started

- Scaffolded the content-ingestion Spring Boot service (hexagonal: domain/application/adapter/config)
- LrcParser: parses `[mm:ss.xx]` timestamped lines, normalizes tenths/centisecond/millisecond precision to integer ms
- Metadata tags (`[ti:]`, `[ar:]`, `[length:]`) captured into a map instead of being read as lyric lines

**Branch:** `feature/BE-1.1-lrc-parser`
