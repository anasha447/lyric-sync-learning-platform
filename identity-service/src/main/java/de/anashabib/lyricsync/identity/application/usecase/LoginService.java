package de.anashabib.lyricsync.identity.application.usecase;

import de.anashabib.lyricsync.identity.application.port.in.SignInUseCase;
import de.anashabib.lyricsync.identity.application.port.in.SignOutUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.Credentials;
import de.anashabib.lyricsync.identity.application.port.in.dto.SignedIn;
import de.anashabib.lyricsync.identity.application.port.in.exception.NotSignedInException;
import de.anashabib.lyricsync.identity.application.port.in.exception.TooManyAttemptsException;
import de.anashabib.lyricsync.identity.application.port.in.exception.WrongCredentialsException;
import de.anashabib.lyricsync.identity.application.port.out.AccountStore;
import de.anashabib.lyricsync.identity.application.port.out.LoginAttemptStore;
import de.anashabib.lyricsync.identity.application.port.out.LoginStore;
import de.anashabib.lyricsync.identity.application.port.out.PasswordHasher;
import de.anashabib.lyricsync.identity.application.port.out.TokenIssuer;
import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.Login;
import de.anashabib.lyricsync.identity.domain.password.PasswordRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
class LoginService implements SignInUseCase, SignOutUseCase {

    private final AccountStore accounts;
    private final LoginStore logins;
    private final LoginAttemptStore attempts;
    private final PasswordHasher passwords;
    private final TokenIssuer tokens;
    private final Clock clock;

    /** Not one transaction: checking a password is slow, and must not hold a database connection. */
    @Override
    public SignedIn signIn(Credentials credentials) {
        EmailAddress email = EmailAddress.of(credentials.email()).orElseThrow(WrongCredentialsException::new);
        Duration wait = attempts.count(email, clock.instant());
        if (wait.isPositive()) {
            throw new TooManyAttemptsException(wait);
        }
        Account account = accounts.findByEmail(email).orElse(null);
        String password = PasswordRule.normalise(credentials.password());
        if (!passwords.matches(password, account == null ? null : account.passwordHash())) {
            throw new WrongCredentialsException();
        }
        attempts.forget(email);

        Instant now = clock.instant();
        Login login = Login.start(account.id(), credentials.keepSignedIn(), now);
        String refreshToken = tokens.refreshToken();
        logins.start(login, refreshToken, now);
        return new SignedIn(account, login, tokens.accessToken(account, now), refreshToken);
    }

    @Override
    @Transactional(noRollbackFor = NotSignedInException.class) // ending a stolen login must be saved
    public SignedIn renew(String refreshToken) {
        Instant now = clock.instant();
        LoginStore.Found found = running(refreshToken, now);
        Login login = found.login().visited(now);
        String newToken = tokens.refreshToken();
        logins.renew(login, refreshToken, newToken, now);
        // read again, so a new role works without signing in again
        Account account = accounts.findById(login.accountId()).orElseThrow(NotSignedInException::new);
        return new SignedIn(account, login, tokens.accessToken(account, now), newToken);
    }

    @Override
    @Transactional
    public void signOut(String refreshToken) {
        logins.findAndLock(refreshToken).ifPresent(found -> logins.end(found.login().id()));
    }

    @Override
    @Transactional(noRollbackFor = NotSignedInException.class)
    public void signOutEverywhere(String refreshToken) {
        logins.endAll(running(refreshToken, clock.instant()).login().accountId());
    }

    private LoginStore.Found running(String refreshToken, Instant now) {
        LoginStore.Found found = logins.findAndLock(refreshToken).orElseThrow(NotSignedInException::new);
        Login login = found.login();
        if (Login.isStolen(found.replacedAt(), now)) {
            // we can't know who of the two is the thief, so both have to sign in again
            log.warn("A used refresh token came again; ended login {} of account {}", login.id(), login.accountId());
            logins.end(login.id());
            throw new NotSignedInException();
        }
        if (login.isOver(now)) {
            logins.end(login.id());
            throw new NotSignedInException();
        }
        return found;
    }
}
