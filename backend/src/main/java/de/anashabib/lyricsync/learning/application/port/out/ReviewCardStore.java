package de.anashabib.lyricsync.learning.application.port.out;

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

    /** A card for a saved word. One that is already there stays as it is, but a removed one starts again. */
    void addSaved(UUID accountId, UUID entryId, LocalDate today, Instant now);

    void addPicked(UUID accountId, UUID songId, List<HeardWord> words, LocalDate today, Instant now);

    /** Forgets the words picked from this song that were neither saved, answered nor removed. */
    void dropUntouched(UUID accountId, UUID songId);

    /** The words this song already gave, saved or picked. */
    Taken takenFrom(UUID accountId, UUID songId);

    /** Every entry with a card, removed ones too. */
    Set<UUID> entries(UUID accountId);

    /** The longest waiting first. */
    List<ReviewCard> findDue(UUID accountId, LocalDate today);

    Optional<ReviewCard> find(UUID accountId, UUID cardId);

    void answer(ReviewCard card, boolean known, ReviewProgress next, LocalDate today, Instant now);

    /** Takes back this day's answer. @return false if there is none */
    boolean undo(UUID accountId, UUID cardId, LocalDate today);

    /** @return false if the account has no such card */
    boolean remove(UUID accountId, UUID cardId, Instant now);

    void removeEntry(UUID accountId, UUID entryId, Instant now);

    /** @param all saved and picked ones together */
    record Taken(int saved, int all) {
    }
}
