package de.anashabib.lyricsync.learning.adapter.out.identity;

import de.anashabib.lyricsync.learning.application.port.out.AccountDirectory;
import de.anashabib.lyricsync.learning.application.port.out.dto.AccountOverview;
import de.anashabib.lyricsync.learning.application.port.out.dto.AccountPage;
import de.anashabib.lyricsync.learning.application.port.out.dto.AccountTotals;
import lombok.RequiredArgsConstructor;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
class AccountDirectoryAdapter implements AccountDirectory {

    private static final String ACCOUNTS = "/api/auth/accounts";

    private final IdentityClient identity;

    @Override
    public AccountPage page(String accessToken, String email, int page) {
        return identity.get(accessToken, ParameterizedTypeReference.<AccountPage>forType(AccountPage.class),
                ACCOUNTS + "?email={email}&page={page}", email, page).orElseThrow();
    }

    @Override
    public Optional<AccountOverview> find(String accessToken, UUID accountId) {
        return identity.get(accessToken, ParameterizedTypeReference.<AccountOverview>forType(AccountOverview.class), ACCOUNTS + "/{id}", accountId);
    }

    @Override
    public AccountTotals totals(String accessToken) {
        return identity.get(accessToken, ParameterizedTypeReference.<AccountTotals>forType(AccountTotals.class), ACCOUNTS + "/totals").orElseThrow();
    }
}
