package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport.Played;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport.Favourite;
import de.anashabib.lyricsync.catalog.AllSongs;
import de.anashabib.lyricsync.dictionary.WordMeanings;
import de.anashabib.lyricsync.learning.application.port.in.ExportUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport.FinishedSong;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport.Heard;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport.Review;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport.Started;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport.Word;
import de.anashabib.lyricsync.learning.application.port.out.AccountData;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import de.anashabib.lyricsync.learning.application.port.out.StoredActivityReader;
import de.anashabib.lyricsync.learning.application.port.out.dto.StoredActivity;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;

/** Not one transaction: the identity-service may be slow, and must not hold a database connection. */
@Service
@RequiredArgsConstructor
class ExportService implements ExportUseCase {

    private final AccountData accounts;
    private final LearnerStore learners;
    private final StoredActivityReader activity;
    private final AllSongs songs;
    private final WordMeanings dictionary;

    @Override
    public LearnerExport export(UUID accountId, String accessToken) {
        Map<String, Object> account = accounts.of(accessToken);
        Instant now = Instant.now();
        learners.add(Learner.create(accountId, now)); // the news about the account can be slower than its first click
        StoredActivity stored = activity.of(accountId);
        Map<UUID, String> titles = songs.titles().stream().collect(toMap(AllSongs.Title::id, AllSongs.Title::title));
        Map<UUID, WordMeanings.Word> words = dictionary.of(Stream.concat(
                stored.savedWords().stream().map(StoredActivity.Word::entryId),
                stored.reviews().stream().map(StoredActivity.Review::entryId)).collect(toSet()));

        return new LearnerExport(now, account, learners.get(accountId),
                stored.finishedSongs().stream().map(song -> new FinishedSong(song.songId(), titles.get(song.songId()), song.firstTime(), song.times())).toList(),
                stored.songDays(),
                stored.savedWords().stream().map(word -> new Word(name(words, word.entryId()), word.savedAt(), word.heardIn().stream()
                        .map(heard -> new Heard(heard.songId(), titles.get(heard.songId()), heard.lineId(), heard.savedAt())).toList())).toList(),
                stored.reviews().stream().map(card -> new Review(name(words, card.entryId()), card.knownInARow(), card.nextOn(),
                        card.songId() == null ? null : titles.get(card.songId()), card.createdAt(), card.removedAt(), card.answers())).toList(),
                stored.favourites().stream().map(song -> new Favourite(song.songId(), titles.get(song.songId()), song.addedAt())).toList(),
                stored.startedSongs().stream().map(song -> new Started(song.songId(), titles.get(song.songId()), song.positionMs(),
                        song.playedAt(), song.removedAt())).toList(),
                stored.playedSongs().stream().map(song -> new Played(song.songId(), titles.get(song.songId()), song.lastOn())).toList());
    }

    private static String name(Map<UUID, WordMeanings.Word> words, UUID entryId) {
        WordMeanings.Word word = words.get(entryId);
        return word == null ? null : word.lemma();
    }
}
