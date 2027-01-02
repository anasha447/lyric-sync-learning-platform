package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedLines;
import de.anashabib.lyricsync.learning.application.port.out.PlayedSongStore;
import de.anashabib.lyricsync.learning.application.port.out.PlayedSongStore.Source;
import de.anashabib.lyricsync.learning.application.port.out.ReviewCardStore;
import de.anashabib.lyricsync.learning.domain.model.HeardWord;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Which words get a card (ADR-0018). Runs in the caller's transaction, with the learner locked. */
@Component
@RequiredArgsConstructor
class ReviewCards {

    static final int NEW_A_DAY = 5;
    private static final int WORDS_PER_SONG = 5;
    private static final int SONGS_AT_ONCE = 5; // each costs a query
    private static final Set<String> WORTH_LEARNING = Set.of("NOUN", "VERB", "ADJ"); // AUX is "sein", "haben", …

    private final ReviewCardStore cards;
    private final PlayedSongStore played;
    private final PublishedLines lines;
    private final Random random = new Random();

    void saved(Learner learner, UUID entryId, UUID songId, Instant now) {
        if (cards.addSaved(learner.accountId(), entryId, learner.dayOf(now), now)) {
            played.gaveWords(learner.accountId(), songId, 1);
        }
    }

    void removed(UUID accountId, UUID entryId, Instant now) {
        cards.removeEntry(accountId, entryId, now);
    }

    /** From now on the song can give words, and its rested words come back. */
    void played(Learner learner, UUID songId, Instant now) {
        played.played(learner.accountId(), songId, learner.dayOf(now), WORDS_PER_SONG, now);
    }

    /** How many of today's new words are still missing. */
    int missingToday(Learner learner, Instant now) {
        return Math.max(0, NEW_A_DAY - cards.pickedSince(learner.accountId(), learner.startOfDay(now)));
    }

    boolean hasMore(UUID accountId) {
        return !played.sources(accountId, 1).isEmpty();
    }

    /** What {@link #pick} would bring today. A little too many while a song has fewer words than it may give. */
    int comingToday(Learner learner, Instant now) {
        int left = played.sources(learner.accountId(), SONGS_AT_ONCE).stream().mapToInt(Source::wordsLeft).sum();
        return left == 0 ? 0 : Math.min(left, missingToday(learner, now));
    }

    boolean hasAny(UUID accountId) {
        return !cards.entries(accountId).isEmpty();
    }

    /** Words of the played songs, then random ones from the library. */
    void pickMore(Learner learner, int count, Instant now) {
        int missing = count - pick(learner, count, now);
        if (missing == 0) {
            return;
        }
        String level = learner.level() == null ? null : learner.level().name();
        lines.randomWords(level, WORTH_LEARNING, cards.entries(learner.accountId()), missing).forEach(word ->
                cards.addPicked(learner.accountId(), word.songId(), List.of(new HeardWord(word.entryId(), word.lineId())), learner.dayOf(now), now));
    }

    /** @return how many it found */
    int pick(Learner learner, int count, Instant now) {
        UUID accountId = learner.accountId();
        Set<UUID> known = cards.entries(accountId);
        List<HeardWord.Song> songs = played.sources(accountId, SONGS_AT_ONCE).stream().map(source -> wordsOf(source, known)).toList();
        Map<UUID, List<HeardWord>> picked = HeardWord.mixed(songs, known, count, random);
        picked.forEach((songId, words) -> {
            cards.addPicked(accountId, songId, words, learner.dayOf(now), now);
            played.gaveWords(accountId, songId, words.size());
        });
        Set<UUID> knownNow = cards.entries(accountId);
        songs.stream().filter(song -> song.words().stream().allMatch(word -> knownNow.contains(word.entryId())))
                .forEach(song -> played.isUsedUp(accountId, song.id()));
        return picked.values().stream().mapToInt(List::size).sum();
    }

    private HeardWord.Song wordsOf(Source source, Set<UUID> known) {
        return new HeardWord.Song(source.songId(), source.wordsLeft(), lines.wordsOf(source.songId()).stream()
                .filter(word -> WORTH_LEARNING.contains(word.partOfSpeech()) && !known.contains(word.entryId()))
                .map(word -> new HeardWord(word.entryId(), word.lineId())).toList());
    }
}
