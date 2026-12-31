package de.anashabib.lyricsync.identity.application.usecase;

import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleSignIn;
import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleUser;
import de.anashabib.lyricsync.identity.application.port.out.AccountStore;
import de.anashabib.lyricsync.identity.application.port.out.GoogleProofs;
import de.anashabib.lyricsync.identity.application.port.out.LoginAttemptStore;
import de.anashabib.lyricsync.identity.application.port.out.LoginStore;
import de.anashabib.lyricsync.identity.application.port.out.PasswordHasher;
import de.anashabib.lyricsync.identity.application.port.out.TokenIssuer;
import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The moment between two lookups, which GoogleLoginTest with its real database meets only by luck. */
class GoogleSignInServiceTest {

    private static final EmailAddress EMAIL = new EmailAddress("anna@example.com");
    private static final GoogleUser ANNA = new GoogleUser("google-anna", EMAIL.value(), true);

    private final AccountStore accounts = mock();
    private final TokenIssuer tokens = mock();
    private final GoogleSignInService service = new GoogleSignInService(accounts, mock(LoginStore.class), mock(LoginAttemptStore.class),
            mock(PasswordHasher.class), mock(GoogleProofs.class), tokens, mock(ApplicationEventPublisher.class),
            mock(TransactionTemplate.class), Clock.systemUTC());

    @Test
    void aSecondClickSignsInWhenTheFirstHasJustMadeTheAccount() {
        Account made = Account.withGoogle(EMAIL, ANNA.id(), Instant.now());
        when(accounts.findByGoogleId(ANNA.id())).thenReturn(Optional.empty()); // not there yet
        when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(made));       // now it is
        when(tokens.accessToken(any(), any())).thenReturn("access");
        when(tokens.refreshToken()).thenReturn("refresh");

        assertThat(service.signIn(ANNA, true)).isInstanceOfSatisfying(GoogleSignIn.Done.class,
                done -> assertThat(done.signedIn().account()).isEqualTo(made));
    }

    @Test
    void anotherGoogleUserWithTheSameAddressStillNeedsThePassword() {
        when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(Account.withGoogle(EMAIL, "somebody-else", Instant.now())));

        assertThat(service.signIn(ANNA, true)).isInstanceOf(GoogleSignIn.PasswordNeeded.class);
    }
}
