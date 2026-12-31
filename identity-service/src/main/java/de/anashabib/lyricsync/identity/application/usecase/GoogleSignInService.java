package de.anashabib.lyricsync.identity.application.usecase;

import de.anashabib.lyricsync.identity.AccountCreated;
import de.anashabib.lyricsync.identity.application.port.in.GoogleSignInUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleSignIn;
import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleUser;
import de.anashabib.lyricsync.identity.application.port.in.dto.SignedIn;
import de.anashabib.lyricsync.identity.application.port.in.exception.GoogleEmailNotConfirmedException;
import de.anashabib.lyricsync.identity.application.port.in.exception.LinkNotValidException;
import de.anashabib.lyricsync.identity.application.port.in.exception.TooManyAttemptsException;
import de.anashabib.lyricsync.identity.application.port.in.exception.WrongCredentialsException;
import de.anashabib.lyricsync.identity.application.port.out.AccountStore;
import de.anashabib.lyricsync.identity.application.port.out.GoogleProofs;
import de.anashabib.lyricsync.identity.application.port.out.LoginAttemptStore;
import de.anashabib.lyricsync.identity.application.port.out.LoginStore;
import de.anashabib.lyricsync.identity.application.port.out.PasswordHasher;
import de.anashabib.lyricsync.identity.application.port.out.TokenIssuer;
import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.Login;
import de.anashabib.lyricsync.identity.domain.password.PasswordRule;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
class GoogleSignInService implements GoogleSignInUseCase {

    private final AccountStore accounts;
    private final LoginStore logins;
    private final LoginAttemptStore attempts;
    private final PasswordHasher passwords;
    private final GoogleProofs proofs;
    private final TokenIssuer tokens;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;
    private final Clock clock;

    @Override
    public GoogleSignIn signIn(GoogleUser user, boolean keepSignedIn) {
        Instant now = clock.instant();
        Optional<Account> known = accounts.findByGoogleId(user.id());
        if (known.isPresent()) {
            return new GoogleSignIn.Done(start(known.get(), keepSignedIn, now));
        }
        EmailAddress email = Optional.ofNullable(user.email()).filter(text -> user.emailVerified())
                .flatMap(EmailAddress::of).orElseThrow(GoogleEmailNotConfirmedException::new);
        Optional<Account> sameAddress = accounts.findByEmail(email);
        if (sameAddress.isPresent()) {
            if (user.id().equals(sameAddress.get().googleId())) { // a second click: the first has just made this account
                return new GoogleSignIn.Done(start(sameAddress.get(), keepSignedIn, now));
            }
            return new GoogleSignIn.PasswordNeeded(proofs.create(new GoogleProofs.Proof(sameAddress.get().id(), user.id(), keepSignedIn), now));
        }
        Account account = Account.withGoogle(email, user.id(), now);
        SignedIn signedIn = transaction.execute(status -> {
            if (!accounts.add(account)) {
                return null;
            }
            events.publishEvent(new AccountCreated(account.id(), account.emailVerified()));
            return start(account, keepSignedIn, now);
        });
        // a second click was faster by a moment, so now the account is there
        return signedIn == null ? signIn(user, keepSignedIn) : new GoogleSignIn.Done(signedIn);
    }

    @Override
    public SignedIn connect(String proofText, String password) {
        Instant now = clock.instant();
        GoogleProofs.Proof proof = proofs.read(proofText).orElseThrow(GoogleSignInService::startAgain);
        Account account = accounts.findById(proof.accountId()).orElseThrow(GoogleSignInService::startAgain);
        Duration wait = attempts.count(account.email(), now);
        if (wait.isPositive()) {
            throw new TooManyAttemptsException(wait);
        }
        if (!passwords.matches(PasswordRule.normalise(password), account.passwordHash())) {
            throw new WrongCredentialsException();
        }
        return transaction.execute(status -> {
            if (!accounts.connectGoogle(account.id(), proof.googleId())) {
                throw startAgain();
            }
            accounts.confirmEmail(account.id(), now); // Google has confirmed the same address
            attempts.forget(account.email());
            return start(accounts.findById(account.id()).orElseThrow(), proof.keepSignedIn(), now);
        });
    }

    private SignedIn start(Account account, boolean keepSignedIn, Instant now) {
        Login login = Login.start(account.id(), keepSignedIn, now);
        String refreshToken = tokens.refreshToken();
        logins.start(login, refreshToken, now);
        return new SignedIn(account, login, tokens.accessToken(account, now), refreshToken);
    }

    private static LinkNotValidException startAgain() {
        return new LinkNotValidException("This took too long. Choose \"Continue with Google\" again.");
    }
}
