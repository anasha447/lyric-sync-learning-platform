package de.anashabib.lyricsync.identity.application.usecase;

import de.anashabib.lyricsync.identity.application.port.in.ListAccountsUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.AccountPage;
import de.anashabib.lyricsync.identity.application.port.in.dto.AccountTotals;
import de.anashabib.lyricsync.identity.application.port.in.exception.AccessTokenOverException;
import de.anashabib.lyricsync.identity.application.port.in.exception.NotAdminException;
import de.anashabib.lyricsync.identity.application.port.out.AccountOverviewStore;
import de.anashabib.lyricsync.identity.application.port.out.AccountStore;
import de.anashabib.lyricsync.identity.application.port.out.TokenIssuer;
import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.AccountOverview;
import de.anashabib.lyricsync.identity.domain.model.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
class ListAccountsService implements ListAccountsUseCase {

    private static final int PAGE_SIZE = 20;
    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    private final AccountOverviewStore overviews;
    private final AccountStore accounts;
    private final TokenIssuer tokens;
    private final Clock clock;

    @Override
    public AccountPage page(String accessToken, String email, int page) {
        onlyAdmins(accessToken);
        String wanted = email.strip().toLowerCase(Locale.ROOT); // as addresses are stored
        return new AccountPage(overviews.list(wanted, (long) page * PAGE_SIZE, PAGE_SIZE), page, PAGE_SIZE, overviews.count(wanted));
    }

    @Override
    public Optional<AccountOverview> find(String accessToken, UUID id) {
        onlyAdmins(accessToken);
        return overviews.find(id);
    }

    @Override
    public AccountTotals totals(String accessToken) {
        onlyAdmins(accessToken);
        LocalDate firstOfMonth = LocalDate.now(clock.withZone(BERLIN)).withDayOfMonth(1);
        return new AccountTotals(overviews.count(""), overviews.countSince(firstOfMonth.atStartOfDay(BERLIN).toInstant()));
    }

    /** The role comes from the database, not from the token: who isn't an admin any more is out at once. */
    private void onlyAdmins(String accessToken) {
        Account asking = tokens.accountOf(accessToken).flatMap(accounts::findById).orElseThrow(AccessTokenOverException::new);
        if (asking.role() != Role.ADMIN) {
            throw new NotAdminException();
        }
    }
}
