package de.anashabib.lyricsync.identity.application.port.out;

import de.anashabib.lyricsync.identity.domain.model.AccountOverview;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountOverviewStore {

    /** The newest first. Empty text matches every address. */
    List<AccountOverview> list(String partOfEmail, long offset, int limit);

    long count(String partOfEmail);

    long countSince(Instant time);

    Optional<AccountOverview> find(UUID id);
}
