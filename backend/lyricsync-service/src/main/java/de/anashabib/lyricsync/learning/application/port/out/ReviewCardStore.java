package de.anashabib.lyricsync.learning.application.port.out;

import de.anashabib.lyricsync.learning.domain.model.enums.Exercise;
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

    /** A card for a saved word. In an exercise it is already in it stays as it is; where it was removed it starts again. @return false if nothing changed */
    boolean addSaved(UUID accountId, UUID entryId, LocalDate today, Instant now);

    void addPicked(UUID accountId, UUID songId, List<HeardWord> words, LocalDate today, Instant now);

    /** How many words we picked from this moment on, removed ones too. */
    int pickedSince(UUID accountId, Instant start);

    /** Every entry with a card, removed ones too. */
    Set<UUID> entries(UUID accountId);

    /** The longest waiting first. Without picked words that wait for their song. */
    List<ReviewCard> findDue(UUID accountId, Exercise exercise, LocalDate today);

    Optional<ReviewCard> find(UUID accountId, UUID cardId, Exercise exercise);

    void answer(ReviewCard card, Exercise exercise, boolean known, ReviewProgress next, LocalDate today, Instant now);

    /** Takes back this day's answer. @return false if there is none */
    boolean undo(UUID accountId, UUID cardId, Exercise exercise, LocalDate today);

    /** @return false if the account has no such card */
    boolean remove(UUID accountId, UUID cardId, Exercise exercise, Instant now);

    /** From every exercise. */
    void removeEntry(UUID accountId, UUID entryId, Instant now);
}
