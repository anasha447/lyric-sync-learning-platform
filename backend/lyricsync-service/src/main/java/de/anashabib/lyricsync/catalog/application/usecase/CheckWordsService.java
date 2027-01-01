package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.SongCorrected;
import de.anashabib.lyricsync.catalog.application.port.in.CheckWordsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.EntryChoice;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongWords;
import de.anashabib.lyricsync.catalog.application.port.in.dto.WordCorrection;
import de.anashabib.lyricsync.catalog.application.port.out.DictionaryPort;
import de.anashabib.lyricsync.catalog.application.port.out.DictionaryPort.Entry;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort.Correction;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort.StoredToken;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongLine;
import de.anashabib.lyricsync.catalog.domain.model.enums.SongStatus;
import de.anashabib.lyricsync.catalog.domain.validation.SongRejectedException;
import de.anashabib.lyricsync.catalog.domain.validation.ValidationError;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import static java.util.stream.Collectors.toSet;

@Component
@RequiredArgsConstructor
class CheckWordsService implements CheckWordsUseCase {

    private static final int MOST_MEANINGS = 3;

    private final SongRepositoryPort songs;
    private final TokenRepositoryPort tokens;
    private final DictionaryPort dictionary;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional(readOnly = true)
    public Optional<SongWords> words(UUID songId) {
        return songs.findById(songId).map(this::wordsOf);
    }

    @Override
    public List<EntryChoice> search(String spelling) {
        return dictionary.search(spelling.strip());
    }

    @Override
    @Transactional
    public Optional<SongWords> correct(UUID tokenId, WordCorrection correction) {
        return tokens.songOf(tokenId).flatMap(songs::findById).map(song -> {
            if (song.status() == SongStatus.PROCESSING) {
                throw new IllegalStateException("The song is being analysed. Correct its words when that is done");
            }
            Map<Integer, List<StoredToken>> stored = tokens.findBySong(song.id());
            StoredToken word = stored.values().stream().flatMap(List::stream)
                    .filter(token -> token.id().equals(tokenId)).findFirst().orElseThrow();
            EntryChoice entry = entryFor(word, correction);

            List<Correction> corrections = new ArrayList<>();
            stored.forEach((line, words) -> words.stream()
                    .filter(other -> correction.wholeSong() ? isSameWord(word, other) : isOneWord(word, other))
                    // both halves of a split verb lead to the same entry
                    .flatMap(found -> words.stream().filter(half -> isOneWord(found, half)))
                    .distinct()
                    .forEach(half -> corrections.add(
                            new Correction(song.lines().get(line).id(), half.token(), entry, correction.meanings()))));
            tokens.correct(song.id(), corrections);
            if (song.status() == SongStatus.PUBLISHED) {
                events.publishEvent(new SongCorrected(song.id(), song.slug().value()));
            }
            return wordsOf(song);
        });
    }

    private static boolean isOneWord(StoredToken word, StoredToken other) {
        return other.id().equals(word.id()) || other.id().equals(word.partnerId());
    }

    /** "an" on its own isn't the "an" of rufe … an, and Leben isn't leben, but every line starts with a capital. */
    private static boolean isSameWord(StoredToken word, StoredToken other) {
        String text = word.token().surface();
        boolean capitalSaysNothing = word.token().index() == 0 || other.token().index() == 0;
        return (capitalSaysNothing ? text.equalsIgnoreCase(other.token().surface()) : text.equals(other.token().surface()))
                && Objects.equals(other.token().separableLemma(), word.token().separableLemma());
    }

    private EntryChoice entryFor(StoredToken word, WordCorrection correction) {
        List<String> meanings = correction.meanings();
        if (correction.entryId() == null) {
            rejectIf(meanings != null, "A word without an entry has no meanings");
            return null;
        }
        EntryChoice entry = dictionary.entry(correction.entryId(), word.token().surface()).orElse(null);
        rejectIf(entry == null, "The dictionary has no such entry");
        if (meanings != null) {
            rejectIf(meanings.isEmpty() || meanings.size() > MOST_MEANINGS || new HashSet<>(meanings).size() < meanings.size(),
                    "Choose one to three different meanings");
            rejectIf(!entry.meanings().containsAll(meanings), "'" + entry.lemma() + "' doesn't have all of these meanings");
        }
        return entry;
    }

    private static void rejectIf(boolean wrong, String message) {
        if (wrong) {
            throw new SongRejectedException(List.of(ValidationError.fileLevel(message)));
        }
    }

    private SongWords wordsOf(Song song) {
        Map<Integer, List<StoredToken>> stored = tokens.findBySong(song.id());
        Map<UUID, Entry> entries = dictionary.entries(stored.values().stream().flatMap(List::stream)
                .map(word -> word.token().dictionaryEntryId()).filter(Objects::nonNull).collect(toSet()));
        return new SongWords(song.id(), song.lines().stream()
                .filter(line -> stored.containsKey(line.lineIndex()))
                .map(line -> lineOf(line, stored.get(line.lineIndex()), entries))
                .toList());
    }

    private static SongWords.Line lineOf(SongLine line, List<StoredToken> words, Map<UUID, Entry> entries) {
        return new SongWords.Line(line.id(), line.lineIndex(), line.rawText(), line.contextualTranslation(),
                words.stream().map(word -> {
                    Entry entry = word.token().dictionaryEntryId() == null ? null : entries.get(word.token().dictionaryEntryId());
                    return new SongWords.Word(word.id(), word.token().surface(), word.token().charStart(), word.token().charEnd(),
                            word.token().separableLemma() == null ? word.token().lemma() : word.token().separableLemma(),
                            entry == null ? word.token().partOfSpeech() : entry.partOfSpeech(), word.status().name(),
                            word.corrected(), word.partnerId(), word.token().dictionaryEntryId(),
                            entry == null ? List.of() : word.meaningsOutOf(entry.meanings(), line.contextualTranslation()));
                }).toList());
    }
}
