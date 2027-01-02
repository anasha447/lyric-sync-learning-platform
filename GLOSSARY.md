# Deutify

English speakers learn German by listening to songs with synced, tappable lyrics and by reviewing the words they save along the way.

## Catalog

**Song**:
A recording with its timed lyrics, artist, level and license that learners play.
_Avoid_: Track, content

**Cover**:
The square picture shown for a song: uploaded by an admin, or generated from the song's title when none is uploaded.
_Avoid_: Album art, thumbnail

**Line**:
One timed lyric line of a song, with a start time, an end time and an optional line translation.
_Avoid_: Lyric line, song line, verse

**Instrumental line**:
A timed line without words.

**Token**:
One word occurrence at a fixed position inside a line.
_Avoid_: Word (when the occurrence is meant)

**Line translation**:
The English rendering of a whole line, shown only when the learner asks for it.
_Avoid_: Subtitle

**Ingestion**:
Turning an uploaded audio file and its `.lrc` text into a song with lines.
_Avoid_: Import, upload (upload is only the transfer)

**Song status**:
Where a song is in its lifecycle: Draft, Processing, Ready for review, Published or Failed.

**Draft**:
A song that is stored but not yet sent for analysis.

**Lyrics check**:
An AI's reading of a song's lyrics, before the song is analysed.

**Mark**:
A place in the lyrics that may be misheard. It stays open until the admin accepts a correction or ignores it.
_Avoid_: Error, suggestion (a suggestion is one possible correction of a mark)

**Ready for review**:
A song whose analysis finished and which waits for an admin to resolve unmatched tokens.

**Publishing**:
Making a song visible in the library. Needs a level and no unmatched tokens.

**Level**:
The CEFR difficulty of a song, or the level a learner studies at: A1, A2, B1 or B2.
_Avoid_: Difficulty, grade

**Category**:
A group of songs for one situation, such as "Before sleep". An admin decides which songs belong to it.
_Avoid_: Mood, genre, tag

**License**:
The legal basis for showing a song: public domain or CC0, CC BY, CC BY-SA, own recording, or written permission.

## Dictionary

**Dictionary entry**:
A headword with its part of speech, gender for nouns, and English meanings.
_Avoid_: Word, vocab, definition

**Key forms**:
The forms to learn together with a word: the plural of a noun ("die Herzen"), and the present, past and perfect of a verb ("er geht, er ging, er ist gegangen").
_Avoid_: Conjugation, inflections, principal parts

**Lemma**:
The base form of a word, such as *gehen* for *ging*.
_Avoid_: Root, stem, infinitive

**Form**:
An inflected spelling that points to a dictionary entry, such as *ging* → *gehen*.

**Gender**:
Masculine, feminine or neuter, the grammatical gender of a noun.
_Avoid_: Article (the article is how gender is shown: der, die, das)

**Separable verb**:
A verb whose prefix splits off in a sentence, such as *rufe … an* → *anrufen*.

**Analysis run**:
One request to analyse a song. A song can have several runs one after another, but it waits for only one at a time.
_Avoid_: Job, attempt

**Partner token**:
The other half of a split separable verb in the same line.

**Match status**:
Whether a token is linked to a dictionary entry (Matched) or still needs an admin (Unmatched).

## People

**Account**:
A person's login identity: an email address, a role, and one or both ways to sign in (password, Google).
_Avoid_: User (ambiguous), profile

**Login**:
One sign-in of an account in one browser. It ends by signing out, or after 25 days without a visit.
_Avoid_: Session, token family

**Learner**:
The learning side of an account: display name, level, learning reasons, timezone, saved words and progress.
_Avoid_: User, student

**Display name**:
The optional name a learner wants to be called, used to greet them.
_Avoid_: Username (logins use email; there are no usernames)

**Onboarding**:
The three questions on a first visit that set up a guest or learner: display name, level and learning reasons.

**Learning reason**:
One of the reasons a learner gave for learning German; a learner can have several.

**Guest**:
A visitor learning without an account; their onboarding answers and completions live only in their browser until they sign up.

**Admin**:
An account allowed to ingest, review and publish songs, and to see the list of learners.

## Learning

**Word lookup**:
Opening a word's card to see its meanings, base form and gender.
_Avoid_: Word tap (a tap on a phone plays from the line), definition

**Guest lookup limit**:
The number of word lookups a guest gets each day before they're asked to sign up.

**Song player**:
The bar on the song page that plays the song and holds the controls for learning with it: speed, repeat, translation.
_Avoid_: Player bar

**Mini player**:
The small bar on every other page that keeps the loaded song playing and leads back to it.

**Listen**:
One time a song was really played: 30 seconds of it, or half of a song shorter than a minute.
_Avoid_: Play, view, stream

**Continue listening**:
The songs a person started but didn't finish, without the ones they removed. Everybody has their own.
_Avoid_: History, recently played

**Full listen**:
A listen that reached the end of the song. It is counted for the song; a Completion belongs to a learner.

**Fill the gap**:
An exercise in which a line misses a word and the learner types what they hear: in the review, or as an optional way to play a song.
_Avoid_: Cloze, quiz

**Grammar focus**:
An optional highlight of the words of a song that stand in one case, Akkusativ or Dativ.

**Favourite**:
A song a learner marked to find it again. Only published songs are shown.
_Avoid_: Like, bookmark, saved song (words are saved, songs are favourites)

**Saved word**:
A dictionary entry a learner chose to review. A learner has at most one saved word per dictionary entry.
_Avoid_: Vocab item, card, flashcard

**Sighting**:
One line of a song a saved word was saved from. A saved word collects sightings, one per line.

**Review**:
One answer to a review card: "Easy" or "Hard". In a gap it is known, known with a hint, or missed.
_Avoid_: Quiz, grade

**Mistake**:
What was wrong with the first answer in a gap: the spelling, the article, the form, the English meaning instead of the word, or another word.

**Review card**:
A word that comes back, with a line it was heard in: a saved word, or one picked from a song the learner played.

**Due**:
A review card whose day has come.

**Completion**:
A learner played a song to its end at least once. The last five seconds belong to the end.

**Daily goal**:
What makes a day done: one finished song or three reviewed words.

**Learned**:
A word the learner knew five times without missing it in between. It no longer comes back.
