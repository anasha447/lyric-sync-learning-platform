package de.anashabib.lyricsync.identity.application.port.in;

import de.anashabib.lyricsync.identity.application.port.in.dto.AccountPage;
import de.anashabib.lyricsync.identity.application.port.in.dto.AccountTotals;
import de.anashabib.lyricsync.identity.application.port.in.exception.AccessTokenOverException;
import de.anashabib.lyricsync.identity.application.port.in.exception.NotAdminException;
import de.anashabib.lyricsync.identity.domain.model.AccountOverview;

import java.util.Optional;
import java.util.UUID;

/**
 * All accounts, for admins. Every method checks whose access token it gets, and throws
 * {@link AccessTokenOverException} or {@link NotAdminException}.
 */
public interface ListAccountsUseCase {

    /**
     * The newest first.
     *
     * @param email a part of the address, or empty for everybody
     */
    AccountPage page(String accessToken, String email, int page);

    Optional<AccountOverview> find(String accessToken, UUID id);

    AccountTotals totals(String accessToken);
}
