package de.anashabib.lyricsync.identity.application.port.out;

import de.anashabib.lyricsync.identity.domain.model.AccountData;

import java.util.Optional;
import java.util.UUID;

public interface AccountDataStore {

    Optional<AccountData> find(UUID accountId);
}
