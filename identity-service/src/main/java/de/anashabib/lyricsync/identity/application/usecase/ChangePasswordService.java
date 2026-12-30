package de.anashabib.lyricsync.identity.application.usecase;

import de.anashabib.lyricsync.identity.application.port.in.ChangePasswordUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.MailRequested;
import de.anashabib.lyricsync.identity.application.port.in.dto.NewPassword;
import de.anashabib.lyricsync.identity.application.port.in.dto.SignedIn;
import de.anashabib.lyricsync.identity.application.port.in.exception.FormRejectedException;
import de.anashabib.lyricsync.identity.application.port.in.exception.FormRejectedException.Problem;
import de.anashabib.lyricsync.identity.application.port.in.exception.NotSignedInException;
import de.anashabib.lyricsync.identity.application.port.in.exception.TooManyAttemptsException;
import de.anashabib.lyricsync.identity.application.port.out.AccountStore;
import de.anashabib.lyricsync.identity.application.port.out.EmailTokenStore;
import de.anashabib.lyricsync.identity.application.port.out.LoginAttemptStore;
import de.anashabib.lyricsync.identity.application.port.out.LoginStore;
import de.anashabib.lyricsync.identity.application.port.out.PasswordHasher;
import de.anashabib.lyricsync.identity.application.port.out.TokenIssuer;
import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.EmailToken;
import de.anashabib.lyricsync.identity.domain.model.Login;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;
import de.anashabib.lyricsync.identity.domain.password.PasswordRule;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Hashing is slow on purpose, so it always happens outside of a transaction. */
@Service
@RequiredArgsConstructor
class ChangePasswordService implements ChangePasswordUseCase {

    private final MailedLinks links;
    private final RunningLogins running;
    private final PasswordRule passwordRule;
    private final PasswordHasher passwords;
    private final AccountStore accounts;
    private final LoginStore logins;
    private final LoginAttemptStore attempts;
    private final EmailTokenStore emailTokens;
    private final TokenIssuer tokens;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;
    private final Clock clock;

    /** Whether there is an account is looked up later, in the background: here every address takes the same time. */
    @Override
    @Transactional
    public void forgot(String emailText) {
        EmailAddress email = EmailAddress.of(emailText).orElseThrow(() ->
                new FormRejectedException(List.of(new Problem("email", "This doesn't look like an email address."))));
        events.publishEvent(MailRequested.now(email.value(), MailPurpose.RESET_PASSWORD, clock.instant()));
    }

    @Override
    public SignedIn reset(NewPassword request) {
        Instant now = clock.instant();
        EmailToken link = links.find(request.token(), MailPurpose.RESET_PASSWORD, now);
        Account account = accounts.findById(link.accountId()).orElseThrow();
        String hash = checkAndHash("password", request.password(), account);

        Login login = Login.start(account.id(), request.keepSignedIn(), now);
        String refreshToken = tokens.refreshToken();
        transaction.executeWithoutResult(status -> {
            links.use(link, now);
            accounts.changePassword(account.id(), hash);
            accounts.confirmEmail(account.id(), now); // the mail arrived, so the address is theirs
            logins.endAll(account.id());
            attempts.forget(account.email());
            logins.start(login, refreshToken, now);
        });
        Account changed = accounts.findById(account.id()).orElseThrow();
        return new SignedIn(changed, login, tokens.accessToken(changed, now), refreshToken);
    }

    @Override
    public void change(String refreshToken, String currentPassword, String newPassword) {
        Instant now = clock.instant();
        Login login = running.find(refreshToken, now);
        Account account = accounts.findById(login.accountId()).orElseThrow(NotSignedInException::new);
        if (account.passwordHash() == null) {
            throw rejected("currentPassword", "You have no password yet. Use \"Forgot password\" to set one.");
        }
        // counted like a login: somebody at an open computer mustn't try passwords here without a limit
        Duration wait = attempts.count(account.email(), now);
        if (wait.isPositive()) {
            throw new TooManyAttemptsException(wait);
        }
        if (!passwords.matches(PasswordRule.normalise(currentPassword), account.passwordHash())) {
            throw rejected("currentPassword", "This isn't your current password.");
        }
        String hash = checkAndHash("newPassword", newPassword, account);
        transaction.executeWithoutResult(status -> {
            accounts.changePassword(account.id(), hash);
            logins.endOthers(account.id(), login.id());
            emailTokens.useAll(account.id(), MailPurpose.RESET_PASSWORD, now);
            attempts.forget(account.email());
        });
    }

    private String checkAndHash(String field, String text, Account account) {
        String password = PasswordRule.normalise(text);
        List<Problem> problems = passwordRule.problemsOf(password, account.email()).stream()
                .map(message -> new Problem(field, message)).toList();
        if (!problems.isEmpty()) {
            throw new FormRejectedException(problems);
        }
        return passwords.hash(password);
    }

    private static FormRejectedException rejected(String field, String message) {
        return new FormRejectedException(List.of(new Problem(field, message)));
    }
}
