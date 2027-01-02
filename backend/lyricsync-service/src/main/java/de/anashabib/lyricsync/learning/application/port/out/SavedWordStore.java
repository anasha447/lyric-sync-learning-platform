package de.anashabib.lyricsync.learning.application.port.out;

import de.anashabib.lyricsync.learning.domain.model.SavedWord;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Every method asks for the account, so a word can't be reached without knowing whose it is. */
public interface SavedWordStore {

    /**
     * Until this transaction ends, nobody else can save or remove the same word.
     *
     * @param newId the id for a new word
     * @return newId, or the id of the word that was already there
     */
    UUID add(UUID accountId, UUID entryId, UUID newId, Instant now);

    /** @return false if the word was already heard in this line */
    boolean addSighting(UUID savedWordId, UUID songId, UUID lineId, Instant now);

    Optional<SavedWord> find(UUID accountId, UUID savedWordId);

    /** The newest first. */
    List<SavedWord> find(UUID accountId, int skip, int most);

    /** All of them, the newest first. */
    List<SavedWord> findAll(UUID accountId);

    long count(UUID accountId);

    /** @return false if the account has no such word */
    boolean remove(UUID accountId, UUID savedWordId);
}
