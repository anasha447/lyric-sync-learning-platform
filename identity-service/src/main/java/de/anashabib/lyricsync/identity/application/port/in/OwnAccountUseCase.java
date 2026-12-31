package de.anashabib.lyricsync.identity.application.port.in;

import de.anashabib.lyricsync.identity.domain.model.AccountData;

import java.util.Optional;

/** What the law gives everybody: seeing what we store, and having it deleted. */
public interface OwnAccountUseCase {

    /** Empty if the access token is over or the account is gone. */
    Optional<AccountData> data(String accessToken);

    /**
     * Deletes the account with its logins and mails, and tells the backend.
     *
     * @param password null if the learner confirms with a fresh Google login
     */
    void delete(String refreshToken, String password);
}
