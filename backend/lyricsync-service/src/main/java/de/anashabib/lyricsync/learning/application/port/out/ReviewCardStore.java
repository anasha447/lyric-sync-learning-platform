package de.anashabib.lyricsync.learning.application.port.out;

import de.anashabib.lyricsync.learning.domain.model.enums.Exercise;
import de.anashabib.lyricsync.learning.domain.model.enums.Mistake;
import de.anashabib.lyricsync.learning.domain.model.enums.Recall;
import de.anashabib.lyricsync.learning.domain.model.HeardWord;
import de.anashabib.lyricsync.learning.domain.model.ReviewCard;
import de.anashabib.lyricsync.learning.domain.model.ReviewProgress;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Call the changing methods only while the learner is locked (LearnerStore.getToChange). */
public interface ReviewCardStore {

    /** A card for a saved word: today a word card, tomorrow a gap. In an exercise it is already in it stays as it is; where it was removed it starts again. @return false if nothing changed */
    boolean addSaved(UUID accountId, UUID entryId, LocalDate today, Instant now);

    /** @param first the exercise it comes in today; the other one has its turn tomorrow */
    void addPicked(UUID accountId, UUID songId, HeardWord word, Exercise first, LocalDate today, Instant now);

    /** @param createdAt a word that takes its place counts for the same day */
    record Untouched(UUID cardId, UUID songId, Instant createdAt) {
    }

    /** Which of these cards we picked and the learner never answered, saved or removed, in any exercise. */
    List<Untouched> untouched(UUID accountId, List<UUID> cardIds);

    /** As if the word had never been picked: it can come again another time. */
    void takeBack(UUID accountId, UUID cardId);

    /** How many words we picked from this moment on, removed ones too. */
    int pickedSince(UUID accountId, Instant start);

    /** Every entry with a card, removed ones too. */
    Set<UUID> entries(UUID accountId);

    /** The longest waiting first. Without words that have their turn in the other exercise or were already in it today, and without picked words that wait for their song. */
    List<ReviewCard> findDue(UUID accountId, Exercise exercise, LocalDate today);

    Optional<ReviewCard> find(UUID accountId, UUID cardId, Exercise exercise);

    void answer(ReviewCard card, Exercise exercise, Recall recall, Mistake mistake, ReviewProgress next, LocalDate today, Instant now);

    /** Takes back this day's answer. @return false if there is none */
    boolean undo(UUID accountId, UUID cardId, Exercise exercise, LocalDate today);

    /** @return false if the account has no such card */
    boolean remove(UUID accountId, UUID cardId, Exercise exercise, Instant now);

    /** From every exercise. */
    void removeEntry(UUID accountId, UUID entryId, Instant now);
}
