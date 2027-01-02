---
name: Deutify
description: Learn German through music. Lyrics light up in time with the song; every word explains itself.
colors:
  page: "#12081F"
  frame: "#181028"
  card: "#211735"
  sound: "#F59E0B"
  on-sound: "#12081F"
  violet: "#8A37D2"
  violet-light: "#B98AF0"
  teal: "#32989A"
  teal-light: "#4FC1C3"
  meaning: "#CFC3E3"
  ink: "#F5F3F7"
  ink-muted: "#B9AEC6"
  gender-der: "#6EA8FE"
  gender-die: "#FF7A8A"
  gender-das: "#8BD66B"
  heart: "#FF7A8A"
  level-fill: "rgba(185, 138, 240, 0.14)"
  level-border: "rgba(185, 138, 240, 0.3)"
  hairline: "rgba(245, 243, 247, 0.12)"
  hairline-strong: "rgba(245, 243, 247, 0.22)"
  error: "#FF6B6B"
typography:
  hero:
    fontFamily: "Plus Jakarta Sans, system-ui, sans-serif"
    fontSize: "2.875rem"
    fontSizePhone: "2.25rem"
    fontWeight: 700
    lineHeight: 1.1
    letterSpacing: "-0.02em"
  section:
    fontFamily: "Plus Jakarta Sans, system-ui, sans-serif"
    fontSize: "2.125rem"
    fontSizePhone: "1.5rem"
    fontWeight: 700
    lineHeight: 1.2
    letterSpacing: "-0.02em"
  statement:
    fontFamily: "Plus Jakarta Sans, system-ui, sans-serif"
    fontSize: "1.625rem"
    fontSizePhone: "1.375rem"
    fontWeight: 700
    lineHeight: 1.3
    letterSpacing: "-0.01em"
  display:
    fontFamily: "Plus Jakarta Sans, system-ui, sans-serif"
    fontSize: "1.875rem"
    fontSizePhone: "1.8125rem"
    fontWeight: 700
    lineHeight: 1.2
    letterSpacing: "-0.02em"
  headline:
    fontFamily: "Plus Jakarta Sans, system-ui, sans-serif"
    fontSize: "1.375rem"
    fontSizePhone: "1.3125rem"
    fontWeight: 700
    lineHeight: 1.25
    letterSpacing: "-0.01em"
  title:
    fontFamily: "Plus Jakarta Sans, system-ui, sans-serif"
    fontSize: "0.9375rem"
    fontWeight: 600
    lineHeight: 1.3
  lyric-active:
    fontFamily: "Plus Jakarta Sans, system-ui, sans-serif"
    fontSize: "2.875rem"
    fontSizePhone: "1.9375rem"
    fontWeight: 700
    lineHeight: 1.22
    letterSpacing: "-0.015em"
  lyric:
    fontFamily: "Plus Jakarta Sans, system-ui, sans-serif"
    fontSize: "1.5625rem"
    fontSizePhone: "1.3125rem"
    fontWeight: 500
    lineHeight: 1.22
  example-active:
    fontFamily: "Plus Jakarta Sans, system-ui, sans-serif"
    fontSize: "1.5625rem"
    fontSizePhone: "1.3125rem"
    fontWeight: 600
    lineHeight: 1.3
  example:
    fontFamily: "Plus Jakarta Sans, system-ui, sans-serif"
    fontSize: "1.125rem"
    fontSizePhone: "1rem"
    fontWeight: 500
    lineHeight: 1.4
  body:
    fontFamily: "Figtree, system-ui, sans-serif"
    fontSize: "0.875rem"
    fontWeight: 400
    lineHeight: 1.5
  reading:
    fontFamily: "Figtree, system-ui, sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.6
  translation-active:
    fontFamily: "Figtree, system-ui, sans-serif"
    fontSize: "1.375rem"
    fontSizePhone: "1.1875rem"
    fontWeight: 400
    lineHeight: 1.4
  translation:
    fontFamily: "Figtree, system-ui, sans-serif"
    fontSize: "1.125rem"
    fontSizePhone: "0.9375rem"
    fontWeight: 400
    lineHeight: 1.4
  label:
    fontFamily: "Figtree, system-ui, sans-serif"
    fontSize: "0.8125rem"
    fontWeight: 500
    lineHeight: 1.3
    letterSpacing: "0.01em"
  mono:
    fontFamily: "JetBrains Mono, ui-monospace, monospace"
    fontSize: "0.8125rem"
    fontWeight: 500
    lineHeight: 1.3
rounded:
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "24px"
  pill: "9999px"
spacing:
  1: "4px"
  2: "8px"
  3: "12px"
  4: "16px"
  6: "24px"
  8: "32px"
  12: "48px"
  16: "64px"
components:
  button-primary:
    backgroundColor: "{colors.violet}"
    textColor: "{colors.ink}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
    padding: "0 20px"
    height: "40px"
    heightTouch: "48px"
  button-secondary:
    backgroundColor: "transparent"
    textColor: "{colors.violet-light}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
    padding: "0 20px"
    height: "40px"
    heightTouch: "48px"
  button-play:
    backgroundColor: "{colors.sound}"
    textColor: "{colors.on-sound}"
    rounded: "{rounded.pill}"
    size: "44px"
    sizePhone: "48px"
  card-song:
    backgroundColor: "{colors.card}"
    textColor: "{colors.ink}"
    rounded: "{rounded.lg}"
    padding: "12px"
  badge-level:
    backgroundColor: "{colors.level-fill}"
    borderColor: "{colors.level-border}"
    textColor: "{colors.violet-light}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
    padding: "2px 10px"
  option-card:
    backgroundColor: "{colors.card}"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.lg}"
    padding: "20px"
  option-card-selected:
    backgroundColor: "{colors.violet}"
    textColor: "{colors.ink}"
  sidebar:
    backgroundColor: "{colors.frame}"
    textColor: "{colors.ink}"
    width: "240px"
    widthClosed: "64px"
  song-player:
    backgroundColor: "{colors.frame}"
    textColor: "{colors.ink}"
    height: "76px"
    heightPhone: "92px"
  mini-player:
    backgroundColor: "{colors.frame}"
    textColor: "{colors.ink}"
    height: "72px"
  input:
    backgroundColor: "{colors.frame}"
    textColor: "{colors.ink}"
    typography: "{typography.body}"
    rounded: "{rounded.md}"
    padding: "0 14px"
    height: "40px"
    heightTouch: "48px"
---

# Design System: Deutify

## Overview

**Creative North Star: "A quiet desk at night, lit for one song"**

Headphones on, a small lamp, one song. The room is dark and calm, and the play button is the lamp: it glows warm when the music starts, and nowhere else is that colour used. The line being sung is the brightest thing on the page. Everything else stays quiet, so the learner can listen.

This is deliberately **not** the usual language-app look. The common recipe for language learning (playful clay shapes, bright blocks, country flags, mascots, confetti) is what we reject; Deutify should feel like a premium music app that happens to teach. Motion is part of the identity: smooth, unhurried, never bouncy, and always tied to sound.

The system has two modes:
- **Operate** for the app itself (home, library, the player, review, vocabulary, settings): clarity and consistency first, with brand in the details.
- **Persuade** for the public landing page, which may be bolder: the full-bleed cover glow and the moving wave as its hero.

**Key Characteristics:**
- Dark only in v1. Colours are named by their job, so a light theme (v1.1, "Study Lamp") can change the values without touching a component.
- Light comes from the music: warm amber glows only where sound is.
- The active lyric is large and white, and rests in the middle of the screen.
- Nouns carry their gender in colour; the ⓘ on the song page explains it.
- Smooth, spring-without-bounce motion; a living sine wave while playing, a straight line when paused.
- Flat surfaces, hairline borders, almost no shadows.
- Compact on a PC, roomy for fingers: the size follows the pointer, not only the screen.

## Colors

A quiet violet night, with warm amber for sound and teal for meaning. Violet and amber are the colours of the Deutify logo.

### Logo
A D with headphones and an amber wave. D and headphones share **one light from the top left**, across the whole logo. The shape and the direction of the light never change; the colours follow the background:

| | Violet, from top left to bottom right | Wave | Weakest contrast |
|---|---|---|---|
| **On dark** | `#EBDDFF` → `#B98AF0` → `#9A55E8` | `#F59E0B` | 4.5:1 |
| **On light** (emails, print, the later light theme) | `#A566EC` → `#8A37D2` → `#5B1E9E` | `#D97706` | 3.0:1 |

The violets that aren't in the palette are for the logo only. Files: `web/public/brand/`, as SVG, with WebP copies where SVG isn't possible. The D alone is for places under 32 px, such as the browser tab.

In CSS each colour is a variable named by its job (`--color-page`, `--color-frame`, `--color-card`, `--color-sound`, …; Tailwind makes `bg-page` and the like from them). A theme changes the variables, nothing else. Components use only these names, never a colour's look ("plum") and never a raw value.

### Primary
- **Violet** (`#8A37D2`): fills only: primary buttons (`ink` on it 5.36:1), the selected onboarding card, switches when on. Never text, and never the only sign of a state on `card` (2.87:1).
- **Violet Light** (`#B98AF0`): violet as text, icons and lines: links, **focus rings**, secondary buttons, level badges, grammar notes (7.37:1 on `page`, 6.42:1 on `card`).

### Sound
- **Sound** (`#F59E0B`, warm amber): the play button's fill, the flowing timeline, the breathing glow. Icons on it are `on-sound` (`#12081F`, 9.05:1), in every theme.

### Tertiary
- **Teal** (`#32989A`): the check on completed songs.
- **Teal Light** (`#4FC1C3`): translation text (9.02:1 on `page`, 7.87:1 on `card`).

### Gender
Explained by the legend: see Components → Gender token.
- **der, masculine** (`#6EA8FE`, blue): 8.05:1 on `page`, 7.02:1 on `card`.
- **die, feminine** (`#FF7A8A`, coral): 7.78:1 / 6.78:1.
- **das, neuter** (`#8BD66B`, green): 11.04:1 / 9.63:1.

Under red-green colour blindness (deuteranopia, about 1 in 12 men) **die** and **das** both turn tan and look almost alike. That is why the word card always writes the article and the gender in words. Learners can turn the colours off in Settings.

### Heart
- **Heart** (`#FF7A8A`): the favourite button and Favourites in the navigation. The same red as *die*, under its own name, so either can change alone.

### Neutral
- **Page** (`#12081F`): the background, the deepest layer. Also the first CSS rule on `html, body`, so there is never a white flash.
- **Frame** (`#181028`): the sidebar, the menu, the players, inputs, sheets.
- **Card** (`#211735`): elevated content: song cards, option cards, the word card, review cards. Little colour of its own, so der, die and das stay easy on the eyes.
- **Ink** (`#F5F3F7`): primary text and icons (17.63:1 on `page`, 15.38:1 on `card`).
- **Ink Muted** (`#B9AEC6`): secondary text, inactive lyric lines, times at rest, placeholders (9.19:1 on `page`, 8.02:1 on `card`).
- **Meaning** (`#CFC3E3`): the English under a German line, everywhere. Soft lavender belongs to our violets and never competes with the blue, red and green of the nouns (owner's decision, FE-5.20).
- **Hairline** (`rgba(245, 243, 247, 0.12)`): borders and dividers. `page`, `frame` and `card` are close together (1.15:1 at most), so inputs, sheets and frames that lie on them have this border. Song cards, tiles and the stage don't: their covers show where they are.
- **Hairline Strong** (`rgba(245, 243, 247, 0.22)`): the same border when its card is hovered or selected.
- **Error** (`#FF6B6B`): form and load errors, always with an alert icon and a sentence (7.01:1 on `page`, 6.62:1 on `frame`, 6.11:1 on `card`). It only appears in forms and messages, never in lyrics, so it can't be mistaken for **die**. A warning is an icon and normal text, without a colour.

### Named Rules
**The Sound Rule.** Amber means music: the play button, the timeline, the playing glow. Two more places have it, because they bring the learner back to the music (owner's decision, FE-5.15): **Review** in the navigation, with its icon, number and dot, and the **weekly goal**. Not on levels, covers, other icons, notes or warnings.

**The Fill-Not-Text Rule.** Violet and amber are fills. As text, use `violet-light` or `ink`.

**The Marker Rule.** Gender is never *only* a colour: the word card and screen readers say it in words. The lyrics themselves show only the colour, without letters above the nouns (owner's decision, FE-5.11).

## Typography

**Display Font:** Plus Jakarta Sans (fallback: system-ui, sans-serif)
**Body Font:** Figtree (fallback: system-ui, sans-serif)
**Mono Font:** JetBrains Mono (fallback: ui-monospace, monospace)

**Character:** Plus Jakarta Sans is geometric with warm round shapes: confident for headings and big enough to sing along to. Figtree carries everything you read quickly: translations, navigation, forms. It is round and friendly like the headings, so small texts keep our warm voice. JetBrains Mono keeps every number in its place.

All three are **self-hosted** (`@fontsource-variable`), never loaded from Google's servers: a German court ruled that this leaks visitors' IP addresses (GDPR). `font-display: swap`, with only the weights listed below loaded. All three support German characters (ä, ö, ü, ß, ẞ).

### Hierarchy
- **Hero** (700, 46 px; phone 36 px), **Section** (700, 34 px; phone 24 px) and **Statement** (700, 26 px; phone 22 px): the landing page only.
- **Display** (700, 30 px; phone 29 px): the word in the word card on a PC, onboarding questions, the line on Home's stage.
- **Headline** (700, 22 px; phone 21 px): page titles ("Your A2 songs"), section heads on Home, the song title beside the lyrics.
- **Title** (600, 15 px): song card titles, card headings, option cards.
- **Lyric Active** (700, 46 px; phone 31 px): the line being sung.
- **Lyric** (500, 25 px; phone 21 px): every other lyric line, in `ink`, quieter with its distance (see Motion → The singing line). The landing page shows its example line smaller (**Example**, 25 and 18 px; phone 21 and 16 px).
- **Body** (Figtree 400, 14 px): everything in the app that isn't one of the others.
- **Reading** (Figtree 400, 16 px): long texts (Privacy, Impressum), at most 65ch per line, and **text fields on touch devices**: iPhones zoom into a field with smaller text.
- **Translation** (Figtree 400, 18 px; phone 15 px) and **Translation Active** (22 px; phone 19 px): under a lyric line, in `meaning`.
- **Long lines:** a lyric too wide for its row is set smaller until it fits, but never below 26 px (phone 20 px). If it still doesn't fit, it goes back to its normal size and takes two even rows. Translations never shrink; they wrap.
- **One size on the song page of a phone:** every lyric line is 22 px (600) and every translation 16 px, sung or not. The sung line stands out by its light and its translation. Long lines take two rows in the same size.
- **Label** (Figtree 500, 0.8125rem, 0.01em): buttons, badges, navigation, form labels. Sentence case, no all-caps.
- **Mono** (JetBrains Mono 500, 0.8125rem, `font-variant-numeric: tabular-nums`): times (`1:24 / 3:05`), counters, review counts.

### Named Rules
**The Steady Numbers Rule.** Any number that changes while you watch (timers, counters) is set in JetBrains Mono with tabular figures, so nothing jumps.

**The One Voice Rule.** Only the active lyric is set at Lyric Active size. Nothing else on the song page may compete with it.

## Layout

**Grid and spacing.** A 4 px base, using the steps 4, 8, 12, 16, 24, 32, 48, 64. Content is at most 1200 px wide, centred; reading text at most 65ch.

**Breakpoints.**
- **Phone** (< 768 px): one column, a top bar (56 px) with the menu button, 16 px side margins. **No bar with pages at the bottom:** that edge belongs to the player.
- **Tablet** (768–1023 px): the sidebar and players of the PC with touch sizes, 24 px margins.
- **Desktop** (≥ 1024 px): sidebar, 32 px margins.

**Sizes follow the pointer.**
| | Mouse (`pointer: fine`) | Finger (`pointer: coarse`) |
|---|---|---|
| Buttons, inputs | 40 px | 48 px |
| Navigation rows | 40 px, icon 18 px | 44 px, icon 20 px |
| Round icon buttons | 36 px | 44 px |
| Play button | 44 px, icon 19 px | 48 px, icon 20 px |

With a finger, every target is at least 44 × 44 px. With a mouse a control may look smaller; where there is room, its clickable area is still 44 px.

**App shell.**
- **Tablet and desktop:** the sidebar on the left (`frame`): 64 px of icons, or 240 px open. While it's open, the page moves aside and is never covered (see Navigation).
- **Phone:** the top bar with the **menu button** at the left (44 px) and the page's name; the menu slides in from the left.
- **Both hold, in this order:** the wordmark; Home, Library, Favourites; under "Learn" Review, which opens **Word cards** and **Fill the gap** below it, and Saved words; the **account block** at the bottom (see Components).
- **Reviews due** never hide: each exercise has its number in amber; while Review is closed, their sum stands next to it. In the small sidebar an amber dot sits on the icon, and a small amber dot on the phone's menu button says that some wait. Screen readers hear "Menu, 5 reviews due".
- **The bottom edge:** the song player on the song page, the mini player elsewhere, or nothing. With nothing there, no space is kept for it.
- **Phone screens:** full height is `100dvh`, never `100vh`. Bars at the bottom add `env(safe-area-inset-bottom)`, so the phone's own bar never lies over a control.
- **Directions:** spacing and alignment use logical properties (`ms`, `pe`, `text-start`), because Arabic translations are planned (PRODUCT.md, v2). Then only Arabic text runs from right to left; the players, the timeline and the menu stay as they are.

**Song card grid.** 2 columns on phones, 3 on tablets, 4 on desktop, 5 above 1440 px; 16 px gaps (24 px on desktop). Up to 3 songs get larger cards (3 columns from tablets on), so the page doesn't look empty.

**Landing page.** The public front door at `/`, without the sidebar and the phone's navigation. Content is at most 1144 px wide (1080 px without its edges), with 56 px above and below each section (32 px on a phone). Somebody who is signed in goes straight to Home.
1. **Header:** the logo with the name, "Songs" (not on a phone) and **Sign up**, plain like the link beside it, because most visitors have no account yet. It opens the popup, which also leads to "Log in".
2. **Hero:** *"Learn German with songs."* (Hero), one sentence, **Start listening** (48 px, leads to Home), *"Listen and learn for free."*, four lyric lines and the large wave over a 56 px play button. On a 1440 × 900 screen all of it fits without scrolling. A violet and a teal light lie behind it.
3. **The large wave** runs across the whole page: calm at both edges, tallest above the play button, the same on both sides. The line **stands still**, also when paused; only the amber moves over it, from left to right, and then starts again at the left. It runs from the first moment: one round takes 16 s, on a phone 26 s. The button stops it. With reduced motion it waits for a press on ▶.
   **The lyrics** run with it: the active line keeps its place, with one line above and two below, and the four lines move through it in a loop. Place, size and colour glide together over `duration-slow`, as on the song page.
4. **Every word explains itself** with a word card, **Replay the moment** with a review card. Both are examples: their buttons feel like real ones, but do nothing.
5. **Pick a song to listen to:** four songs of the library, from different categories and with different covers as far as the library allows. The song card shows the category between level and length. A fifth, narrower card, **See more**, leads to the Library. Phones swipe and see a part of the next card.
6. **A statement** (*"A language belongs in your heart, not just your head."*), centred, without a box, then a last **Start listening**.

The hero shows an example we wrote, without sound. Before the launch a real song that we may use takes its place. The page never hints at a mobile app: no phone frames, no store buttons.

**Home, top to bottom.** Option 1 of three, chosen by the owner (FE-5.17).
1. Welcome line: *"Welcome back, Anas"* (Headline), or *"Welcome back"* without a name. On a first visit *"Learn German with songs."*, nothing else. On a PC the search field is at the right; on a phone a search button in the top bar.
2. **The stage**, without a box, in a wide violet and teal light: a cover of 320 px (240 px on tablets; on phones the full width, a little lower than a square), the title (Headline), the line (Display: the lyrics are what to look at) and one button.
   - **The stage is a player.** Its button plays and pauses here, without leaving Home: **Start listening**, **Continue** or **Pause**. Beside it: back 5 s (once the song is loaded), translation, heart and ✕. **All lyrics**, like the cover, leads to the song page.
   - It shows the loaded song, wherever it was started: *Now playing* with **the line that is sung right now**, its nouns in their colours, its translation and the wave timeline. All players show the same song at the same moment.
   - Without a loaded song: *Continue listening*, the song that was left last, with the line and the time where the person stopped; or *Song of the day*, the same for everybody, all day.
   - While a song is being fetched, three dots take the place of the button's icon.
   - **One player at a time:** while the stage's buttons are on the screen, the mini player waits below the edge. It slides in when they are scrolled away.
3. **More started songs**, at most nine: small tiles (cover 56 px, title, progress, ✕), three in a row; phones swipe. A press plays the song on the stage. ✕ takes a song out at once, and the toast offers **Undo** for 7 s.
4. **Reviews waiting** (FE-5.8): *"5 moments are waiting for you"* with **Review now**. Hidden for guests and when nothing is due. One is *"1 moment is waiting for you"*.
5. **Rows of songs:** "New songs", then up to two categories that have enough songs. Five cards on a PC; phones and tablets swipe and see a part of the next one. **See all** opens the library with that choice.

**Search field.** A `card` pill with a magnifier. "Search" stands still, and after it *song*, *artist* and *level* are typed and deleted in turn (90 ms a letter, then 2.5 s to read). It stops as soon as somebody writes. With reduced motion: *"Search song, artist or level"*.

**Favourites.** Built without a canvas, as the owner asked (FE-5.23).
- **Top:** the three newest covers like records on a table (160 px, 128 px on phones; the newest in front, the others at 88 % turned by 9°), in the heart's soft light. Beside them the title and the number of songs; on phones below them, without the title.
- **Rows,** the newest first: the cover (64 px, 56 px on phones) plays the song here, the name opens the lyrics, then category, level and length in columns, and the filled heart. Phones show level and length under the name, without the category.
- **Started songs** show the time left with a thin violet bar, and go on from there.
- **The heart** takes the song out at once; the toast has Undo for 7 seconds and the song returns to its old place. The loaded song's row is `card`, its button amber while it plays.

**Saved words.** Option 1, "A list, the word beside it", chosen by the owner (FE-5.22).
- **Above the list:** the search ("German or English", 320 px on a PC; it searches while somebody types), then one row with All, *der*, *die*, *das*, Verbs, Other and the order (Newest, Oldest, Most heard). *der*, *die* and *das* have their colours, the chosen one is violet with `ink`. The address keeps the choice.
- **A row, 60 px:** the song's cover at 44 px with a small Play button, the word at 18 px, its meaning in `meaning`, and from 1280 px on the line with the word marked in it. Phones put the meaning under the word. Here the whole noun has its gender's colour, article included: it helps to remember the article. In the open word only the article has it.
- **At the end of a row** a filled bookmark in the blue of *der* takes the word out, like **Saved** in the open word.
- **Play on the cover** plays only the line; amber while it sounds. A song that was playing stops and waits for Play. If the song starts again, the line stops.
- **An open word:** a `card` beside the list from 1024 px on, 340 px wide. It has its column even while nothing is open, so the list never jumps. On a phone the row itself grows into it. It shows the word at `display`, meanings, plural or verb forms, the line with an amber Play and its translation, the song with "Heard in 3 lines", and **Saved**.
- **Taking a word out:** a toast says *"die Stadt is removed"* with **Undo** for 7 seconds. Only then is it deleted, with everything learned about it.
- **If the song isn't in the library now:** a note in place of the cover, and *"The song of this word isn't in the library now."*
- **Nothing found:** *"No saved word for “Himmel”."* or *"No words with das yet."* → **Show all words**

**Library.** Option 1, "Everything at once", chosen by the owner (FE-5.21). From top to bottom:
1. **Title and search field** in one row; on a phone the field has the whole width and the title is in the top bar.
2. **Categories** with at least three songs: a small cover and the name on `card`, four in a row on a PC; phones and tablets swipe. Without one there is no row.
3. **One filter row:** the levels, then **Not completed** with a border, and "Sort by" on the right. Only the chosen filter has a fill (`violet`). On a phone "All levels" is "All", the row can be swiped, and "Sort by" is an icon.
   - **Not completed** shows the songs somebody started, the last played first, each with its progress; a card and its Play go on where they stopped. It is hidden while there are none, and has no "Sort by".
   - **Sort by** offers only the orders the backend names.
4. **The song card grid**, then **Show more songs**.

The address keeps the choice, so Back from a song returns to it. A search or a category takes the place of 2 to 4, with "All songs" as the way back; when nothing is found, *"Did you mean one of these?"* shows the closest titles.

**Song page.** Design 2B, chosen by the owner (FE-5.20). No boxes: the song, its lyrics and its light.
- **From 1024 px:** two columns. Left, and always in sight: the cover (260 to 400 px, as high as the window allows) with the heart on it, title, artist, level, and the song player. Right: the lyrics, aligned left, with the ⓘ in the top right corner of the page. There is no bar at the bottom.
- **Below 1024 px:** one column. It starts with a large cover (60 % of the width, at most 300 px) with title, artist and level under it. While the song plays, the cover stays and the lyrics move in the space under it, with the sung line in the middle of that space. Scrolling shrinks the cover into a 64 px row at the top, and the lyrics get the whole page: **Back** (to the library), cover (48 px), title, artist, heart and ⓘ. At the top of the page it is large again, with the first lines under it. A press on the small cover makes it large at any time, with the sung line under it. An open word uses the row too, until it closes. The song player is at the bottom. Neither has a box: the lyrics blur and fade out under them.
- **Behind everything:** the ambient glow (see Elevation).
- **While the song plays,** only the sung line is translated, and the lines get quieter with their distance from it. The lines have room: about nine fit on a phone. For somebody who scrolls away they are all almost at full strength.
- **When the learner pauses,** every line is translated and easy to read (on phones the line they stopped at is a little brighter). The line they stopped at keeps its place; the others glide apart around it over `duration-slow` while the translations fade in. With reduced motion they only fade. Play hides the other translations again. It is the same before the song starts. Opening a word isn't a pause: the translations stay as they are.
- **The sung line rests in the middle** of the free space, from the first line to the last, by smooth auto-scroll; before the song starts, the page rests at the top. Manual scrolling stops it. It goes on when **"Back to line"** is pressed, when the learner jumps to a line or a time, or **by itself when the song meets the learner**: they have scrolled ahead, rested for 1.5 s, and the sung line has come down to the middle of what they see. Scrolling up is free: the page never pulls them back, until they come down to the sung line again or press the button. Scrolling never changes the song's time.
- **Playing from a line:** jumps to the line's exact start time and plays; auto-scroll follows again. How a learner starts it: see Components → Lyric line.

**Onboarding.** Full screen on `page`, no shell. One question centred (Display), options below, progress dots at the top, Back on the left, Skip on the right where allowed.

## Elevation & Depth

Depth comes from **tonal layering and light**, not shadows. Layers from back to front: `page` (background) → `frame` (sidebar, players) → `card` (content). Separation uses hairline borders.

- **Ambient glow:** on the song page, two wide, soft lights in the two colours of the cover: the stronger one (opacity 0.35) behind the cover, the quieter one (0.15) behind the lyrics. They stay in place while the lyrics scroll, and fade in over 600 ms when the song changes.
- **Playing glow:** `box-shadow: 0 0 24px 4px rgba(245, 158, 11, 0.40)` around the play button, breathing (see Motion).
- **Blur:** only the mini player and the phone's top bar use `backdrop-filter: blur(20px)` over `rgba(24, 16, 40, 0.82)` (`frame`), so lyrics scrolling underneath stay faintly visible. The top and bottom of the song page below 1024 px have the same blur over `page` at 70 %, with a soft edge in place of a border. Nowhere else.
- **Overlay shadow:** popovers and sheets only: `0 16px 48px rgba(0, 0, 0, 0.5)`.

### Named Rules
**The Flat-At-Rest Rule.** Surfaces are flat. Light appears only for sound (the playing glow), for focus, or for something floating above the page (popovers, sheets).

## Shapes

Soft and round, never sharp:
- song cards, option cards, the word card: **16 px**
- inputs, chips, small panels: **12 px**
- tooltips: **8 px**
- sheets and dialogs: **24 px** on their top corners
- buttons, badges, the play button, toggles: **pill or circle**

Covers are rounded at 12 px in cards and 16 px on the song page, and are always **square** (1:1). Borders are 1 px `hairline`. Focus rings are 2 px `violet-light` with a 2 px offset, following the element's radius.

**Generated artwork** (for songs without an uploaded cover) is deterministic from the song's slug:
- the slug picks a bright colour pair (from violet, violet-light, teal, teal-light), a gradient angle and one of six soft shapes (circle, arc, wave, bloom, stripe, orbit)
- the gradient fills the whole square; the shape lies on it in see-through `ink`. SVG
- no amber (it means sound) and no dark surface colour (the cover would melt into its card)
- the same song always gets the same art
- the art never contains text

## Motion

Motion is part of Deutify's identity: smooth, unhurried, never bouncy, always tied to the music. Everything below lives in shared motion tokens; components never invent their own timings.

### Tokens
| Token | Value | Use |
|---|---|---|
| `duration-instant` | 150 ms | hover, press, colour changes |
| `duration-standard` | 280 ms | panels, cards, toggles, the play-button morph |
| `duration-slow` | 450 ms | page transitions, the wave flattening, sheet open |
| `duration-ambient` | 600 ms | glow crossfade between songs |
| `ease-out` | `cubic-bezier(0.22, 1, 0.36, 1)` | anything entering or settling |
| `ease-in` | `cubic-bezier(0.4, 0, 1, 1)` | anything leaving (about 20 % shorter than its entrance) |
| `spring-soft` | stiffness 300, damping 35, mass 1 (damping ratio ≈ 1.0: settles without overshoot) | the play button, card lift, word-card pop |
| `stagger` | 30 ms per item, at most 8 items | lists and grids appearing |

### Signature motions
1. **Play ↔ pause morph.** The play triangle morphs into the two pause bars, as one SVG shape that changes its outline (both icons drawn with the same number of points), over `duration-standard` with `spring-soft`. It never swaps icons. Pressing scales the button to 0.94 for `duration-instant`.
2. **Breathing glow.** While playing, the play button's amber glow breathes: 2.4 s, `ease-in-out`, between 50 % and 100 % strength, looping. It stops (fades out over `duration-standard`) on pause.
3. **The wave timeline.**
   - **Playing:** the played part of the timeline is a **sine wave** in `sound`: 3 px stroke, round caps, wavelength 24 px, amplitude 3 px, flowing to the right one wavelength every 1.2 s.
   - **Unplayed part:** a straight 2 px line in `ink` at 20 % opacity.
   - **Pause:** the amplitude eases to **0** over `duration-slow` (`ease-out`), so the wave flattens into a **straight line**.
   - **Play again:** the amplitude grows back over the same time.
   - **Seeking:** a 10 px `sound` thumb appears on hover or drag, and the wave follows the thumb.
   - **Drawing:** SVG, redrawn with `requestAnimationFrame` only while visible and playing.
4. **The singing line.**
   - The active line grows from Lyric to Lyric Active size over `duration-slow`, and its translation opens below it.
   - The other lines are `ink` at 78 %, 64 % and 55 %, by their distance from it: never darker, so the coloured nouns keep 3:1 on `page`.
   - Nothing moves through the line: we only know when a line starts and ends, so it wouldn't match the voice. Words light up one by one when we have a time for each word.
   - From line to line, every line gets its new place once, and all glide there together over `duration-slow` (`ease-out`). Only transforms and opacity move: a height that changes little by little makes the lines around it shake.
5. **Ambient glow** crossfades between songs over `duration-ambient`.

### Everyday motion
- **Pages:** fade in and rise 8 px over `duration-slow` (`ease-out`); leaving pages simply fade out (`ease-in`, 200 ms).
- **Lists and grids:** items fade in and rise 8 px, staggered.
- **Song cards:**
  - hover lifts the cover 4 px, over `duration-instant`
  - the cover zooms 1.03 inside its frame
- **Sidebar and menu:** the sidebar's width and the page beside it move together over `duration-standard`; the phone's menu slides in over `duration-standard`, the page behind it dims.
- **Word card:** on a PC it fades in over the cover (`duration-standard`); below 1024 px it opens under its line (`duration-slow`).
- **Onboarding:**
  - steps slide sideways: the next step enters from 24 px right, the previous one leaves 24 px left
  - the selected option card fills violet and shows its check with `spring-soft`
- **Song header (PC):** glides into the thin bar over `duration-slow` when the song starts.
- **Word panel (wide PC):** fades in and moves 24 px from the right over `duration-standard`, while the lyrics move aside.
- **Skeletons:** a soft shimmer sweeping across every 1.6 s.

### Reduced motion
When `prefers-reduced-motion: reduce` is set:
- every movement becomes a simple crossfade of at most 150 ms
- the wave is always a **straight line**, the play icon crossfades instead of morphing, and the glow is static
- auto-scroll jumps instead of gliding
- nothing loops

### Named Rules
**The Music Moves Rule.** Only things tied to sound may loop: the wave and the play-button glow, and only while playing.

**The No-Bounce Rule.** Springs settle without overshoot. Nothing wobbles, jiggles or bounces.

**The No-Hijack Rule.** Never take over scrolling, never parallax the page, never animate on scroll. One exception (owner's decision, FE-5.20): the large cover of the song page shrinks into the row at the top, exactly as fast as the finger moves the page. Only the learner's own scrolling does that, never the song's. It never stops half way: a short scroll down is enough for the whole page.

## Components

### Buttons
- **Shape:** pill (`rounded.pill`), 40 px high with a mouse, 48 px for fingers.
- **Primary:** `violet` fill, `ink` label (5.36:1). Hover: 8 % lighter, over `duration-instant`; press: scale 0.97.
- **Secondary:** transparent with a 1 px `hairline` border, `violet-light` label. Hover: `card` fill.
- **Ghost:** text only, `violet-light`.
- **Loading:** the label stays and a small spinner replaces the icon (the only place a spinner is allowed).
- **Disabled:** 40 % opacity, no hover.

### Play button (signature)
A 44 px circle (48 px for fingers; on the song page 64 px, on a phone 56 px), `sound` fill, `on-sound` icon. Morph and glow: see Motion. **Space** plays and pauses on every page, also after a click on another button. On Home it starts the song at the top while that one is in sight. It stays a space while somebody writes, belongs to a popup while one is open, and presses the focused button for somebody who uses Tab. Without a song it scrolls. Accessible name changes: "Play" / "Pause".

### Wave timeline (signature)
32 px tall hit area (44 px for fingers, 24 px in the phone's mini player, where the row below needs the room), drawing area 8 px. Times in `mono` on both sides: elapsed in `ink`, total in `ink-muted`; the phone's mini player leaves them out. On the song page the times are below the line, and the wave is half as high again.
- **Click or drag:** seeks.
- **Keyboard:** ←/→ seek ±5 s, Home/End jump to start/end.
- **Screen readers:** `role="slider"` with `aria-valuetext="1 minute 24 seconds of 3 minutes 5 seconds"`.

### The two players (signature)
One song, one sound, two views. What a control needs to be useful decides where it is: speed and translation belong to the lyrics, so they are only where the lyrics are.

| | Song player (song page) | Mini player (every other page) |
|---|---|---|
| **For** | learning with the song | listening on, and the way back |
| **Phone** | the timeline across the width with both times below it, then repeat · back 5 s · play · speed · translation; no box; 124 px | the timeline across the width, as in the song player, below it a small cover (44 px) and title · back 5 s · play · a small close; 84 px |
| **PC** | under the cover: the timeline, then repeat · back 5 s · play · speed · translation | cover and title · back 5 s · play · timeline with times · close; 76 px |

- **Leaving the song page:** the song plays on without a gap in the mini player. Coming back, the lyrics are at the right line.
- **Speed and translation** keep their setting when the learner leaves the song page.
- **Tablets** have the phone's song player and the PC's mini player.
- **Back 5 seconds** is a round arrow with a small 5 in it, without a word; screen readers and the tooltip say it. It is in every player, always left of Play; on Home's stage right of its button.
- **Repeat** is only on the song page. It plays the whole song again when it ends, on every page. Off at first, and for this song only. A single line needs no button: a tap on it plays it again.
- **A press on the cover or title** of the mini player opens the song page. There is no sheet.
- **Loading a page anew** ends every sound. The song is back at the same moment and plays on if the browser allows it; if not, it waits for Play.
- **Close** (✕) stops the song and removes the bar.
- **No song loaded:** no bar and no space for it. Opening a song loads it without playing; if another one was playing, it stops.
- **Pausing for a word:** opening the word card pauses the song. Closing it plays on from the same moment, if the song was playing before. **Hear the line** in the card doesn't change that moment.
- **Review and Saved words:** the song plays on while the learner opens words, turns cards and types. Only hearing a line stops it, and then it waits until the learner presses Play.
- **Other apps and the lock screen:** the song plays on when the phone is locked or another app is open. The lock screen shows cover, title and artist with play, pause and the timeline. It ends when the tab is closed. Without support in the browser, everything else works as before.
- Replaying a line needs no button: a tap on the line does it.

### Song card
- **Layout:** a square cover on top (12 px radius), then the title (Title, up to 2 lines), the **level badge** and the song's length (Mono, `ink-muted`).
- **Play button:** a `page` circle (44 px, 48 px for fingers) in the cover's corner. It plays the song without leaving the page. With a mouse it shows on hover and keyboard focus; fingers always see it. While the song plays it is `sound` with a pause icon, and always visible. The rest of the card leads to the song page.
- **Excluded on purpose:** **no artist name**; the artist appears on the song page.
- **Completed songs:** a small `teal` check on the cover's corner.
- **Background:** `card`, 12 px padding, 16 px radius, without a border.
- **Heart:** the favourite button in the cover's top right corner, 8 px from both edges, always visible.
- **Height:** all cards in a row are as high as the highest one; level and length stand at the bottom. A title of two lines never pushes its card out of the row.
- **Behaviour:** the whole card is one link, except the heart.

### Favourite button
A heart (Lucide, 20 px) in a 36 px circle; on a song card 18 px in 32 px, so it covers less of the picture. For fingers the tap area is 44 px. On song cards, the song of the day and the song page.
- **Off:** an outline in `ink`; `heart` on hover. **On:** filled `heart`, the same red as *die*. Never amber: that means sound.
- **On a cover** the circle is `page` at 80 %, so it shows on every picture.
- It changes at once. If it can't be saved, it changes back and a toast says so.
- **Guests:** opens the login popup. After that the song is added, with the toast *"Added to your favourites"*.

### Level badge
A quiet violet pill: `level-fill` with a 1 px `level-border` and `violet-light` text (Label; 5.1:1 on `card`): "A1", "A2", "B1", "B2". On covers it sits on a `page` 80 % backdrop.

### Gender token
A noun in the lyrics is a button (like every word) whose text takes its gender colour. Screen readers say "masculine", "feminine" or "neuter" after it.

A **legend** behind an ⓘ button is always in sight on the song page. It opens a small `card` panel: der masculine, die feminine, das neuter. Plurals use their singular's gender.

### Lyric line
The translation sits below its line, in `meaning`; when it shows, see Song page. A line has two jobs: moving the song to it (time) and explaining its words (meaning). Each device gets its most natural gesture for each:

| | Play from the line | Look up a word (word card) |
|---|---|---|
| **Phone** | tap anywhere on the line, words included | press and hold a word (500 ms) |
| **PC** | click ▶, the translation, or the line's empty space | click the word |
| **Keyboard, screen readers** | the line's "Play from: …" button | activate the word's button (Enter/Space) |

- **▶ (PC):** a round icon button in `ink-muted` left of the line, brighter on hover. Shown when the line is hovered or has keyboard focus. Never `sound` (the Sound rule). Below 1024 px it would crowd the lines, so there it exists only for screen readers.
- **Line hover (PC):** a faint `card` background behind the line.
- **Words:** each word is a `<button>`: no visible button styling, a 2 px `violet-light` focus ring and a faint light background on hover. Separable verb partners highlight together when either is looked up.
- **Press and hold (phone):** while held, the word gets a faint light background; moving the finger cancels (so scrolling still works). The phone's own text-selection and copy menu is off on lyrics.
- **Translations off:** jumping to a line by tapping one of its words shows that line's translation until the next line starts.

### Word card
- **Place:**
  - *From 1024 px:* exactly in the cover's place, so it covers no lyrics and nothing moves.
  - *Below:* right under the line the word is in, which the page scrolls into sight together with the card. Scrolling leaves it open.
- **Look:** `card` with a light in `violet` (30 %) from the top left, no border. The word is highlighted in its line.
- **Contents:**
  - the **lemma** with its article in the gender colour ("das Herz")
  - 1–3 meanings, in one line
  - the word as sung, its type and its gender in words ("Herzen · Noun, neuter")
  - the key forms, one quiet line each: the name in `ink-muted` (Label), the form in `ink` (Body). A noun has its plural ("die Herzen"), a verb its present, past and perfect ("er ruft an", "er rief an", "er hat angerufen"). A form we aren't sure of has no line
  - with Grammar focus on, for a word in a marked group: a `hairline-strong` divider, then the case with the whole group ("Akkusativ: durch diese Straßen", `ink`) and one short reason ("durch + Akkusativ", `ink-muted`). In the lyrics the group only gets a small "Akk" or "Dat" after it in `violet-light`: no box, line or background, and it isn't a button (owner's decision)
  - **Hear the line:** on a PC the line itself with its translation and an amber play circle; below 1024 px a button with that circle
  - **Save word** (primary, violet)
- **Behaviour:** opening pauses the song, closing plays it on (see The two players). **Hear the line** plays the line once, then stops, and the card stays open. Another word replaces the card; a press elsewhere, ✕ or Escape closes it.
- **When saved:** the button becomes a quiet **Saved** with a filled bookmark in the blue of *der*, like Saved words in the menu. A press takes the word out again. If it can't be saved, a toast says so.
- **A guest past the guest lookup limit** (see PRODUCT.md): the card still opens, with the word as sung and *"You've used today's 5 free words. Sign up to look up as many as you like."* → **Sign up** and **I already have an account**. After either, the card reopens with the meanings.

### Sign-up prompt (guests)
A small dialog (`card`, 24 px radius on phones as a sheet, centred on desktop) when a guest does something that needs an account, such as **Save word**:
- one line: *"Sign up to save words and review them later."*
- **Sign up** (primary) and **I already have an account** (secondary, to Log in)
- both open the login popup over the page; afterwards the action they started (the save, the word card) completes on its own
- closing it changes nothing; the song stays where it was

### Login popup
Signing up and logging in never leave the page: a dialog opens over it.
- **Look:** `frame`, 1 px `hairline`, 24 px radius, `shadow-overlay`; the page behind is dimmed (`page` 60 %) and blurred (8 px). From tablets on it's centred, 440 px wide; on phones a sheet from the bottom. If it's taller than the screen, it scrolls inside.
- **Order:** close button top right, title (Headline) and one line, centred. **Continue with Google** (outlined pill, our own copy of the logo), an "or" line, the fields, "Keep me signed in", one full-width primary button. Last a line to the other form: *"Already have an account? Log in"*. Without a Google client there's no button and no "or" line.
- **Sign up:** name (optional, prefilled from onboarding), email, password, the password again. **Log in:** email, password, *"Forgot password?"*.
- **More steps in the same popup:** check your inbox, forgot password, set a new password, confirm the email, connect Google with the password. The email stays filled in between steps.
- **Passwords:** an eye button shows the text. Errors say what is missing (*"Add 1 more number."*).
- **Behaviour:** Escape, the close button and a press on the page behind close it; nothing typed is kept. Focus stays inside and goes back to where it was. While it sends, the button is disabled and says so.

### Option card (onboarding)
`card`, 16 px radius, 20 px padding, Title text plus a short description in `ink-muted`.
- **Selected:** `violet` fill with a check circle top-right.
- **Layout:** 2 × 2 grid on desktop, stacked on phones.
- **Multi-select** ("Why German?"): checkboxes semantically, same visuals.

### Navigation
- **Rows:** icon (Lucide, 1.5 px stroke) plus the name in Plus Jakarta Sans. Home and Library are `violet-light`, Favourites `heart`, Review (a stack of cards) amber, Saved words (a bookmark) the blue of *der*. Sizes: see Layout.
  - active: `card` background and `ink` text
  - hover: `card` 50 % background
  - **Review** is a button: it opens its two pages below it and stays open until it is pressed again. In the small sidebar it leads to Word cards
- **Sidebar (tablet, PC):**
  - **closed:** 64 px of icons; each is a link with its name as a tooltip
  - **opens** when the mouse rests on it for 200 ms, so passing over it does nothing; also with the arrow button and Ctrl+B. On tablets with the button
  - **stays open** until the learner closes it with the arrow button or Ctrl+B. The browser remembers it. After closing, it waits until the mouse has left before it can open again
  - the page moves aside; the icons don't move. A group's name is a thin line while it's closed
- **Menu (phone):** 280 px wide (at most 82 % of the screen), `frame`, over a dimmed page (`page` 72 %). The menu button opens it. The page behind it, ✕, Escape and choosing a page close it. Focus stays inside and goes back to the button.

### Account block
Bottom of the sidebar and of the phone's menu, in full on Profile. There a card with a round picture (the first letter on `violet`), the name, one line, and sign out; closed, only the picture:
- **Top row:** display name in Title (or "Guest"), with the level badge.
- **Stats:** the last seven days as small dots: done filled in `violet-light`, missed as an outline in `hairline-strong`, today marked; screen readers hear "done" or "missed". Beside them *"Today: 1 song or 3 words"*, or *"Today is done"*.
- **Reviews:** "N reviews due" as a link.
- **Guests:** "Guest" and *"Sign up or log in"*, which opens the login popup. On Profile **Sign up** (primary) and **Log in**.
- **Until the email is confirmed:** a small line, *"Confirm your email"*. On Profile it can be sent again.
- **Signing out:** in that card and on Profile; on every device only on Profile.

### Inputs / Fields
`frame` background, 1 px `hairline` border, 12 px radius, 40 px high with Body text; for fingers 48 px with Reading text. Labels above in Label.
- **In the login popup** (`frame` itself) the background is `page`.
- **Focus:** border becomes `violet-light` plus the focus ring.
- **Error:** message below in `#FF6B6B` with an icon, and `aria-describedby`.
- **Disabled:** 40 % opacity.

### Toasts
Bottom-centre, above the player. `card`, 12 px radius, an icon plus one line. Enter with `spring-soft`, leave after 3 s with a fade. Never for errors that need action; "We couldn't save that. Try again." is fine when the control has already gone back. With a button in it, such as **Undo**, it stays 7 s.
- **Hint** (a variant): the same look, shown for 7 s (no countdown), dismissed early by a tap. Each hint is shown until the person has dismissed it or done what it teaches, then never again: a guest's browser remembers it, and a learner's account does, on every device.
- **The press-and-hold hint** (touch devices): *"Press and hold a word to see what it means."*, when a song opens.

### Skeletons
Shapes of the real content (cover squares, two text lines) in `ink` at 8 % with the shimmer, so they show on `page` and on `card`. Never spinners for page loads.

### Empty and error states
In the middle of the screen on phones and PCs, without a box: the page's own sign from the menu at 32 px on a `card` circle, in a soft light of its colour with two thin rings; the line at `headline` (26 px on a PC); if needed one quiet note; one violet button.
- **Saved words, empty:** *"Listen to a song and save the words you like."*, with the note *"They are kept here, with the line you heard them in."* → **Browse songs**
- **Favourites empty:** *"Press the heart on a song to keep it here."*, with the note *"Then the songs you love are only one step away."* → **Browse songs**
- **Favourites for a guest:** *"Sign up to keep the songs you like in one place."* → **Sign up**
- **Review before the first word:** *"Start with a few random words."*, with the note *"Or play a song. Its words come here, with the line you heard them in."* → **Practise random words**, and a quiet link **Browse songs**. Empty pages show no example words: they would look like the learner's own.
- **Saved words for a guest:** *"Sign up to keep the words you look up."* → **Sign up to save words**
- **Review, done for today:** an amber check, a kind sentence (*"Every word you know makes the next song clearer."*, another one each day) and *"You're done for today, Anas."* → **5 more words**, with a song to listen to below it
- **Review, a guest's two words are done:** *"You've turned today's 2 free cards."* or *"You've filled today's 2 free gaps."* → **Sign up**, and a quiet **I already have an account**
- **Error:** *"We couldn't load this song."* → **Try again**, only for failures a retry can fix (network, server). Never a raw error code.
- **Audio that can't load:** *"We couldn't play this song."* → **Try again**, floating above the player, so the lyrics stay readable.
- **A song that doesn't exist or isn't published (404):** the 404 page, not "Try again".
- **Offline:** a slim notice at the top: *"You're offline. Songs you've opened still play."*

### Cover
Square, `object-fit: cover`. Uploaded covers are served from R2 with long caching. Without one, the generated artwork (see Shapes). Alt text: the song title, except where the title is already visible in the same link (song cards, continue listening, the players): there the cover is decorative (`alt=""`), so screen readers don't read the title twice.

## Pages

- **Onboarding** (3 questions and a last screen): name (optional, "Skip") → level (required) → why German (several, "Skip"). The last screen says *"Your A2 songs are ready"* and fades into Home. Answers live in the browser until sign-up.
- **Home**, **Library**, **Song**: as in Layout.
- **Favourites:** as in Layout.
- **Review:** two pages, **Word cards** and **Fill the gap**; none of its own. Thin bars and *"3 of 7"* say how far the round is. A song plays on until the learner asks for a line. On a PC both pages fit the window without scrolling, down to a height of 600 px with the player: cards, text and distances get smaller below 752 px.
  - **Word cards:** one `card` (28 px corners; 520 px wide and up to 560 px high on a PC, on phones as high as the screen allows). The word stands at the same place and in the same size on both sides (44 px, 52 px on a PC; long words smaller), only the article has the gender's colour. The front has a play button for its line, the line and the song; *"Tap to turn"* or *"Click to turn"* only until the learner knows it
  - a click, Space or Enter turns it: the first short meanings (the song's word card has them all), *"Noun, feminine"*, plural or verb forms, the line with its translation. ← and → beside it (below it on phones) move without answering; on a phone a swipe does too: the card follows the finger, and without a next card it goes back to its place. With reduced motion the sides fade
  - **Hard** and **Easy** on the back, without a day. Then *"die Stadt: easy"* with **Undo**. A hard word comes back tomorrow, not in the same round
  - **…** at the top right: **German first**, **English first** (then the front says nothing in German) and **Remove this word**
  - **Fill the gap:** the play button with a quiet **Slower** beside it, the line, and the gap as only a line under it. The translation would give the word away, so it comes when the gap is solved or skipped. Its place is kept: nothing moves
  - **One hint, and it fits the mistake:** *"Almost. These letters are right: S t a _ t"*; *"Stadt is right. Look at the article once more."*; *"Right word, but another form is sung here."*; *"That's the meaning. Now in German."*; *"That's another word. This one means “city”."*, and the line plays once more, slower. An empty field is no mistake: *"Listen once more, then write what you hear."*
  - After the second mistake: *"You typed die Start. It is die Stadt. Type it once."*, with the wrong letters marked. Then *"Right. die Stadt means city, town."* Two lines are kept free for messages on phones. Buttons for ä ö ü ß, **I don't know** and **Check**. A new gap is quiet until the learner presses play
  - **The end of a round:** *"Nice work, Anas: 7 reviewed"* with *"5 easy, 2 hard"*, or *"4 gaps filled"* with *"3 at once, 1 with a hint, 1 comes back tomorrow"*; **5 more words**, or **Keep going** while some still wait; a song to listen to
  - **After a song** whose words wait: *"5 words are ready to review."* with **Review now**
- **Saved words:** as in Layout.
- **Profile / Settings:**
  - display name, level, learning reasons, gender colours on or off
  - playback defaults
  - export data, delete account
- **Sign up / Log in / Verify email / Reset password:** no pages of their own, but the login popup (see Components). Their addresses, which mails and Google lead to, open it over Home or over the page the learner came from.
- **Privacy, Impressum:** Read mode, 65ch columns, Reading text.
- **404:** a generated-art graphic, *"This page isn't playing."* → **Go home**.
- **Admin** (FE-6.2, FE-6.3): the same tokens in a plain work-tool style: dense tables, no ambient glow, no signature motions except the play button.

## Do's and Don'ts

### Do:
- **Do** set `html, body { background: #12081F }` as the very first CSS rule.
- **Do** keep amber to sound (The Sound Rule) and violet to fills (The Fill-Not-Text Rule).
- **Do** give every gender colour its words: the legend, the word card, screen readers.
- **Do** use the motion tokens for every transition and respect `prefers-reduced-motion`.
- **Do** set times and counters in JetBrains Mono with tabular figures.
- **Do** keep every finger target at least 44 × 44 px and every interactive element keyboard-reachable with a visible focus ring.
- **Do** use the display name sparingly: the welcome line, the profile and the review summary, nowhere else.
- **Do** check every screen at 390 px and 1440 px before calling it done.

### Don't:
- **Don't** show the artist on song cards.
- **Don't** use album art or artist photos without a license; use uploaded or generated covers.
- **Don't** load fonts or any asset from Google or other third-party servers at runtime.
- **Don't** use confetti, mascots, cartoon characters, country flags or claymorphism.
- **Don't** bounce, wobble or overshoot; don't loop anything that isn't tied to playing sound.
- **Don't** hijack scrolling or add parallax.
- **Don't** use `violet` or amber as text.
- **Don't** give a component a colour by its look; use the name of its job.
- **Don't** make a PC control bigger because a finger would need it.
- **Don't** use spinners for page loads (skeletons instead) or show raw error codes.
- **Don't** add a light theme in v1; it's planned for v1.1.
