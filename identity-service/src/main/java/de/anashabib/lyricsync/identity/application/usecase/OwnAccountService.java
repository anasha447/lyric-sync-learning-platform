package de.anashabib.lyricsync.identity.application.usecase;

import de.anashabib.lyricsync.identity.AccountDeleted;
import de.anashabib.lyricsync.identity.application.port.in.OwnAccountUseCase;
import de.anashabib.lyricsync.identity.application.port.in.exception.DeletionNotConfirmedException;
import de.anashabib.lyricsync.identity.application.port.in.exception.DeletionNotConfirmedException.Way;
import de.anashabib.lyricsync.identity.application.port.in.exception.FormRejectedException;
import de.anashabib.lyricsync.identity.application.port.in.exception.FormRejectedException.Problem;
import de.anashabib.lyricsync.identity.application.port.in.exception.NotSignedInException;
import de.anashabib.lyricsync.identity.application.port.in.exception.TooManyAttemptsException;
import de.anashabib.lyricsync.identity.application.port.out.AccountDataStore;
import de.anashabib.lyricsync.identity.application.port.out.AccountStore;
import de.anashabib.lyricsync.identity.application.port.out.LoginAttemptStore;
import de.anashabib.lyricsync.identity.application.port.out.PasswordHasher;
import de.anashabib.lyricsync.identity.application.port.out.TokenIssuer;
import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.AccountData;
import de.anashabib.lyricsync.identity.domain.model.Login;
import de.anashabib.lyricsync.identity.domain.password.PasswordRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
class OwnAccountService implements OwnAccountUseCase {

    private final RunningLogins running;
    private final AccountStore accounts;
    private final AccountDataStore data;
    private final LoginAttemptStore attempts;
    private final PasswordHasher passwords;
    private final TokenIssuer tokens;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;
    private final Clock clock;

    @Override
    public Optional<AccountData> data(String accessToken) {
        return tokens.accountOf(accessToken).flatMap(data::find);
    }

    @Override
    public void delete(String refreshToken, String password) {
        Instant now = clock.instant();
        Login login = running.find(refreshToken, now);
        Account account = accounts.findById(login.accountId()).orElseThrow(NotSignedInException::new);
        confirm(account, login, password, now);
        transaction.executeWithoutResult(status -> {
            if (!accounts.delete(account.id())) {
                throw new NotSignedInException(); // a second click was faster
            }
            attempts.forget(account.email());
            events.publishEvent(new AccountDeleted(account.id()));
        });
        log.info("Account {} was deleted by its owner", account.id());
    }

    private void confirm(Account account, Login login, String password, Instant now) {
        boolean hasPassword = account.passwordHash() != null;
        boolean hasGoogle = account.googleId() != null;
        if (password == null || !hasPassword) {
            if (hasGoogle && login.isFresh(now)) {
                return;
            }
            List<Way> ways = new ArrayList<>();
            if (hasPassword) {
                ways.add(Way.PASSWORD);
            }
            if (hasGoogle) {
                ways.add(Way.GOOGLE);
            }
            throw new DeletionNotConfirmedException(ways);
        }
        // counted like a login: somebody at an open computer mustn't try passwords here without a limit
        Duration wait = attempts.count(account.email(), now);
        if (wait.isPositive()) {
            throw new TooManyAttemptsException(wait);
        }
        if (!passwords.matches(PasswordRule.normalise(password), account.passwordHash())) {
            throw new FormRejectedException(List.of(new Problem("password", "This isn't your current password.")));
        }
    }
}
