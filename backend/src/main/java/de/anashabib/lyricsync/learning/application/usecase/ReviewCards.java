package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedLines;
import de.anashabib.lyricsync.learning.application.port.out.ReviewCardStore;
import de.anashabib.lyricsync.learning.application.port.out.ReviewCardStore.Taken;
import de.anashabib.lyricsync.learning.domain.model.HeardWord;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Which words get a card. Runs in the caller's transaction, with the learner locked. */
@Component
@RequiredArgsConstructor
class ReviewCards {

    private static final int WORDS_PER_SONG = 5;
    private static final int ENOUGH_SAVED = 2;
    private static final Set<String> WORTH_LEARNING = Set.of("NOUN", "VERB", "ADJ"); // AUX is "sein", "haben", …

    private final ReviewCardStore cards;
    private final PublishedLines lines;

    void saved(Learner learner, UUID entryId, UUID songId, Instant now) {
        cards.addSaved(learner.accountId(), entryId, today(learner, now), now);
        if (cards.takenFrom(learner.accountId(), songId).saved() >= ENOUGH_SAVED) {
            cards.dropUntouched(learner.accountId(), songId);
        }
    }

    void removed(UUID accountId, UUID entryId, Instant now) {
        cards.removeEntry(accountId, entryId, now);
    }

    /** Playing the song again brings nothing new. */
    void finished(Learner learner, UUID songId, Instant now) {
        Taken taken = cards.takenFrom(learner.accountId(), songId);
        if (taken.saved() >= ENOUGH_SAVED || taken.all() >= WORDS_PER_SONG) {
            return;
        }
        List<HeardWord> song = lines.wordsOf(songId).stream()
                .filter(word -> WORTH_LEARNING.contains(word.partOfSpeech()))
                .map(word -> new HeardWord(word.entryId(), word.lineId()))
                .toList();
        List<HeardWord> picked = HeardWord.mostRepeated(song, cards.entries(learner.accountId()), WORDS_PER_SONG - taken.all());
        cards.addPicked(learner.accountId(), songId, picked, today(learner, now), now);
    }

    static LocalDate today(Learner learner, Instant now) {
        return LocalDate.ofInstant(now, ZoneId.of(learner.timezone()));
    }
}
