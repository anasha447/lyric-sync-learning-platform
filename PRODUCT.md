# Product
<!-- impeccable:product-schema 1 -->

## Platform
web

## Stack
Next.js API on vinext, deployed to Cloudflare Workers (ADR-0012); TypeScript, Tailwind, shadcn/ui, TanStack Query, Motion. The backend (Spring Modulith, identity-service, nlp-service) runs on a VPS behind Cloudflare; app and API share one origin.

## Users
English speakers learning German at levels A1 to B2 who love music and want to feel the language, not memorize lists. Words stay with them when they belong to a melody, a mood and a moment. They listen on a phone on the way somewhere or at a desk with headphones, in short sessions of 5 to 20 minutes. Many arrive with a concrete reason: moving to or living in a German-speaking country, work, studies, or a love of the music and culture.

A **guest** can listen, read line translations and look up 5 words a day without an account. A **learner** has an account and saves words for review. An **admin** adds and publishes songs.

## Product Purpose
Deutify turns German songs into lessons: the lyrics light up line by line in time with the music, every word can be looked up for its meaning, base form and gender, and saved words come back in spaced-repetition reviews that replay the exact line they were heard in. Success is a learner who comes back daily, remembers words because they remember the song, and moves up a level.

## Positioning
*"Learn German with songs."* The headline of the landing page and of Home at a first visit, so a new visitor knows at once what this is. Under the landing page's button: *"Listen and learn for free."*

The review replays the learner's own moment: the same song, the same line, the same voice. Vocabulary apps show a word on a card; Deutify brings back the bar of music it was learned in. The whole product is built around listening first, not around a course.

## Operating Context
- **Onboarding, first visit, as a guest:** three questions, one per screen, then a last screen:
  1. *"What should we call you?"*: optional display name, up to 30 characters, skippable
  2. *Level*, required, one of four: A1 "I'm just starting", A2 "I know the basics", B1 "I can hold a conversation", B2 "I'm comfortable"
  3. *Why German?*, several allowed, skippable: moving to or living in a German-speaking country; work or career; studies; music, culture and travel
  4. The last screen asks nothing: *"Your A2 songs are ready"*, and leads to Home

  Answers live in the browser until sign-up, then move to the learner. All of them can be changed in Settings.
- **Home:** a welcome line using the display name, continue listening, the song of the day, reviews due, songs for the learner's level, recently added.
- **A song:** play it, read along, jump to a line to hear it again, slow it down, look up words, save them. It plays on while the learner visits other pages, uses another app or locks the phone; looking up a word pauses it, closing the card plays it on.
- **Review:** see the word and hear its line, turn the card, say "Easy" or "Hard".
- **Admin:** upload audio, `.lrc` lyrics, a cover and its note; check the sync; fix words; publish.

## Capabilities and Constraints
- Levels are A1, A2, B1 and B2; nothing above B2 in v1.
- **Guest lookup limit:** a guest gets 5 word lookups a day (reset at their local midnight, counted in their browser; a word counts once a day, and one without a meaning doesn't count); line translations stay unlimited. It's a nudge to sign up, not a paywall: clearing the browser resets it, and guests are never tracked to enforce it.
- **v1 is in English only:** the interface and the line translations. German appears only in the content (lyrics, words, examples).
- **Planned for v2: Arabic translations**, chosen by the learner. Only Arabic text will run from right to left; the players, the timeline and the menu stay from left to right. Until then no Arabic font is loaded, but no layout may assume that text always starts at the left.
- Dark only in v1; a light theme is planned for v1.1.
- Nouns show their gender (der, die, das) by colour. "der die das" on the song page explains the colours; the word card says the gender in words.
- Songs are published only with a license that allows translation and commercial use (ADR-0008). Covers are uploaded by the admin (AI-generated art is fine) with an optional note; songs without a cover get generated artwork.
- No external calls at runtime on behalf of a learner (ADR-0010); fonts are self-hosted.
- Free tiers only, apart from the VPS and the domain.

## Brand Commitments
- Name: **Deutify**, with a capital D. The code, the repository and the servers keep the first name, lyricsync (ADR-0017); a learner never sees it.
- Logo: a D with headphones and an amber wave, in violet lit from the top left (DESIGN.md → Logo). One version for dark backgrounds, one for light ones.
- **Persona:** a friend who shows you a song you end up playing on repeat, and explains what the lyrics mean along the way.
- **Voice:** warm, calm, short and encouraging; speaks to the learner as "you".
  - Clear names for finding things (**Review**, **Saved words**, "Save to review", "Replay line"); warm words in sentences. On Home, due review cards are *"5 moments are waiting for you"*.
  - No study jargon ("drills", "streaks", "mastery") and no jokes about flashcards: our review turns cards too. Say "words on their own".
  - The display name in three places only: the welcome line, the profile, the review summary.
  - Sentence case everywhere. An empty state is one calm sentence and one action. An error is human, with "Try again" where that can help, never a code.
  - No exclamation-mark spam, no childish praise, no invented reviews or ratings.
- **Never:** mascots, confetti, cartoons, country flags, guilt about missed days, loud or crowded pages, a green and black look like Spotify's.
- What we count is explained on the privacy page, and only there. No other page makes promises about tracking.
- **What counts first:** DESIGN.md and this file, then general design guides.
- The owner set the palette, the der/die/das colours, the fonts and the signature motions; DESIGN.md records them.

## Evidence on Hand
- Synced `.lrc` files for the first songs.
- No testimonials, users, ratings or press yet: never invent them.
- Seed content is German folk songs with public-domain lyrics and openly licensed recordings.

## Product Principles
1. **Listening first.** The song is the lesson; every screen serves hearing, reading and understanding it.
2. **Your own moment comes back.** Reviews replay the line a word was saved from.
3. **Calm progress.** Encourage, never pressure: the last seven days inform, and a missed day costs nothing.
4. **Honest content.** Only licensed songs, real data, no invented social proof.
5. **Works without an account.** A guest gets the full listening experience with line translations, and 5 word lookups a day; an account adds unlimited lookups, saving and reviews.

## Accessibility & Inclusion
WCAG 2.2 AA: text contrast at least 4.5:1, keyboard access to the player and every word, visible focus, gender never only by colour (word card, screen readers), `prefers-reduced-motion` respected everywhere, captions are the product itself (lyrics with translation).
