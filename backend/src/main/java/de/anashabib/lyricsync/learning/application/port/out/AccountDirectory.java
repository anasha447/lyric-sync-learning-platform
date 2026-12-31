package de.anashabib.lyricsync.learning.application.port.out;

import de.anashabib.lyricsync.learning.application.port.out.dto.AccountOverview;
import de.anashabib.lyricsync.learning.application.port.out.dto.AccountPage;
import de.anashabib.lyricsync.learning.application.port.out.dto.AccountTotals;

import java.util.Optional;
import java.util.UUID;

/**
 * Everybody's account, from the identity-service. It checks the admin's token itself. All methods throw
 * {@link de.anashabib.lyricsync.learning.application.port.out.exception.NotAdminException} and
 * {@link de.anashabib.lyricsync.learning.application.port.out.exception.AccountServiceDownException}.
 */
public interface AccountDirectory {

    /**
     * The newest first.
     *
     * @param email a part of the address, or empty for everybody
     */
    AccountPage page(String accessToken, String email, int page);

    Optional<AccountOverview> find(String accessToken, UUID accountId);

    AccountTotals totals(String accessToken);
}
