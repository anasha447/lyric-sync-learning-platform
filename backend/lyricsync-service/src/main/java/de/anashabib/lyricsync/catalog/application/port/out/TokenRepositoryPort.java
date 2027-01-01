package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.application.port.in.dto.EntryChoice;
import de.anashabib.lyricsync.catalog.domain.FittingMeanings;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.Token;
import de.anashabib.lyricsync.catalog.domain.model.enums.MatchStatus;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface TokenRepositoryPort {

    /** Removes the song's tokens and stores these, so analysing again never leaves old ones behind. */
    void replace(Song song, SongAnalysis analysis);

    /** All words of a song by line index, in the order they are sung. */
    Map<Integer, List<StoredToken>> findBySong(UUID songId);

    /** The song a word belongs to. */
    Optional<UUID> songOf(UUID tokenId);

    /** The words nobody has decided about, each once, in the order they are sung. */
    List<String> unmatchedWords(UUID songId);

    /** Stores what an admin decided and changes the words. {@link #replace} keeps to it. */
    void correct(UUID songId, List<Correction> corrections);

    /**
     * @param entry    null for a word that needs no meaning
     * @param meanings chosen for this line, or null for those that fit the translation
     */
    record Correction(UUID lineId, Token word, EntryChoice entry, List<String> meanings) {
    }

    /**
     * @param partnerId the id of the token's other half, or null
     * @param meanings  chosen for this line, or null for those that fit the translation
     */
    record StoredToken(UUID id, UUID partnerId, Token token, MatchStatus status, List<String> meanings, boolean corrected) {

        public StoredToken(UUID id, UUID partnerId, Token token) {
            this(id, partnerId, token, token.matchStatus(), null, false);
        }

        /** Up to three, in full: the admin's choice, or what fits the line's translation. */
        public List<String> meaningsOutOf(List<String> all, String translation) {
            return meanings == null ? FittingMeanings.choose(all, translation) : meanings;
        }
    }
}
