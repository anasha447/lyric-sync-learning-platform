package de.anashabib.lyricsync.identity.application.usecase;

import de.anashabib.lyricsync.identity.AccountCreated;
import de.anashabib.lyricsync.identity.application.port.in.SignUpUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.Credentials;
import de.anashabib.lyricsync.identity.application.port.in.dto.MailRequested;
import de.anashabib.lyricsync.identity.application.port.in.dto.SignedIn;
import de.anashabib.lyricsync.identity.application.port.in.exception.EmailTakenException;
import de.anashabib.lyricsync.identity.application.port.in.exception.FormRejectedException;
import de.anashabib.lyricsync.identity.application.port.in.exception.FormRejectedException.Problem;
import de.anashabib.lyricsync.identity.application.port.out.AccountStore;
import de.anashabib.lyricsync.identity.application.port.out.LoginStore;
import de.anashabib.lyricsync.identity.application.port.out.PasswordHasher;
import de.anashabib.lyricsync.identity.application.port.out.TokenIssuer;
import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.Login;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;
import de.anashabib.lyricsync.identity.domain.password.PasswordRule;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
class SignUpService implements SignUpUseCase {

    private final PasswordRule passwordRule;
    private final PasswordHasher passwords;
    private final AccountStore accounts;
    private final LoginStore logins;
    private final TokenIssuer tokens;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;
    private final Clock clock;

    @Override
    public SignedIn signUp(Credentials credentials) {
        String password = PasswordRule.normalise(credentials.password());
        EmailAddress email = check(credentials.email(), password);
        if (accounts.findByEmail(email).isPresent()) {
            throw new EmailTakenException();
        }
        // hashing is slow on purpose, so it happens before the transaction takes a database connection
        Instant now = clock.instant();
        Account account = Account.signUp(email, passwords.hash(password), now);
        Login login = Login.start(account.id(), credentials.keepSignedIn(), now);
        String refreshToken = tokens.refreshToken();
        transaction.executeWithoutResult(status -> {
            if (!accounts.add(account)) {
                throw new EmailTakenException(); // somebody was faster by a moment
            }
            logins.start(login, refreshToken, now);
            events.publishEvent(new AccountCreated(account.id(), account.emailVerified()));
            events.publishEvent(MailRequested.now(email.value(), MailPurpose.CONFIRM_EMAIL, now));
        });
        return new SignedIn(account, login, tokens.accessToken(account, now), refreshToken);
    }

    /** All problems at once, so nobody has to correct the form twice. */
    private EmailAddress check(String emailText, String password) {
        List<Problem> problems = new ArrayList<>();
        EmailAddress email = EmailAddress.of(emailText).orElse(null);
        if (email == null) {
            problems.add(new Problem("email", "This doesn't look like an email address."));
        }
        passwordRule.problemsOf(password, email).forEach(message -> problems.add(new Problem("password", message)));
        if (!problems.isEmpty()) {
            throw new FormRejectedException(problems);
        }
        return email;
    }
}
