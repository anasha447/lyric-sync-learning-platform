package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.AllSongs;
import de.anashabib.lyricsync.learning.application.port.in.LearnerListUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerDetails;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerPage;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerTotals;
import de.anashabib.lyricsync.learning.application.port.out.AccountDirectory;
import de.anashabib.lyricsync.learning.application.port.out.LearnerOverviewReader;
import de.anashabib.lyricsync.learning.application.port.out.LearnerOverviewReader.NameAndLevel;
import de.anashabib.lyricsync.learning.application.port.out.dto.AccountOverview;
import de.anashabib.lyricsync.learning.application.port.out.dto.AccountPage;
import de.anashabib.lyricsync.learning.application.port.out.dto.AccountTotals;
import de.anashabib.lyricsync.learning.application.port.out.dto.LearnerFacts;
import de.anashabib.lyricsync.learning.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.learning.domain.model.enums.LearningReason;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static java.util.stream.Collectors.toMap;

/**
 * Puts together what two services know. The page is asked for as a whole on both sides, never learner by learner.
 * Not one transaction: the identity-service may be slow, and must not hold a database connection.
 */
@Service
@RequiredArgsConstructor
class LearnerListService implements LearnerListUseCase {

    private static final NameAndLevel UNKNOWN = new NameAndLevel(null, null);

    private final AccountDirectory accounts;
    private final LearnerOverviewReader learners;
    private final AllSongs songs;

    @Override
    public LearnerPage page(String accessToken, String email, int page) {
        AccountPage found = accounts.page(accessToken, email, page);
        Map<UUID, NameAndLevel> names = learners.namesOf(found.items().stream().map(AccountOverview::id).toList());
        List<LearnerPage.Item> items = found.items().stream().map(account -> {
            NameAndLevel learner = names.getOrDefault(account.id(), UNKNOWN);
            return new LearnerPage.Item(account.id(), account.email(), learner.displayName(), learner.level(), account.createdAt());
        }).toList();
        return new LearnerPage(items, found.page(), found.size(), found.totalItems(), Math.ceilDiv(Math.toIntExact(found.totalItems()), found.size()));
    }

    @Override
    public Optional<LearnerDetails> find(String accessToken, UUID accountId) {
        return accounts.find(accessToken, accountId).map(account -> {
            LearnerFacts facts = learners.factsOf(accountId);
            Map<UUID, String> titles = facts.finishedSongs().isEmpty() ? Map.of()
                    : songs.titles().stream().collect(toMap(AllSongs.Title::id, AllSongs.Title::title));
            return new LearnerDetails(account.id(), account.email(), account.emailConfirmed(), account.role(), account.signsInWith(),
                    account.createdAt(), facts.displayName(), facts.level(), facts.learningReasons(), facts.lastActiveOn(),
                    facts.savedWords(), facts.favourites(), facts.finishedSongs().stream()
                    .map(song -> new LearnerDetails.FinishedSong(song.songId(), titles.get(song.songId()), song.times(), song.firstTime())).toList());
        });
    }

    @Override
    public LearnerTotals totals(String accessToken) {
        AccountTotals all = accounts.totals(accessToken);
        return new LearnerTotals(all.total(), all.newThisMonth(),
                withZeros(CefrLevel.values(), learners.countPerLevel()), withZeros(LearningReason.values(), learners.countPerReason()));
    }

    private static Map<String, Integer> withZeros(Enum<?>[] all, Map<String, Integer> counted) {
        Map<String, Integer> counts = new LinkedHashMap<>(); // in the order of the enum
        Stream.of(all).map(Enum::name).forEach(name -> counts.put(name, counted.getOrDefault(name, 0)));
        return counts;
    }
}
