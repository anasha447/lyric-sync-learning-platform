package de.anashabib.lyricsync.identity.application.usecase;

import de.anashabib.lyricsync.identity.application.port.in.SendMailUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.MailRequested;
import de.anashabib.lyricsync.identity.application.port.out.AccountStore;
import de.anashabib.lyricsync.identity.application.port.out.EmailTokenStore;
import de.anashabib.lyricsync.identity.application.port.out.MailSender;
import de.anashabib.lyricsync.identity.application.port.out.TokenIssuer;
import de.anashabib.lyricsync.identity.application.port.out.exception.MailRefusedException;
import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.EmailToken;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
class MailService implements SendMailUseCase {

    /** Nobody waits longer than that for a link; they ask for a new one. */
    private static final Duration GIVE_UP_AFTER = Duration.ofHours(1);
    /** Resend's free plan sends 100 mails a day. */
    private static final int WARN_AT_MAILS_PER_DAY = 80;

    private final AccountStore accounts;
    private final EmailTokenStore emailTokens;
    private final TokenIssuer tokens;
    private final MailSender mails;
    private final Clock clock;

    /** Not one transaction: the mail service may be slow, and must not hold a database connection. */
    @Override
    public void send(MailRequested request) {
        Instant now = clock.instant();
        if (now.isAfter(request.requestedAt().plus(GIVE_UP_AFTER))) {
            log.error("Gave up on mail {} ({}): it couldn't be sent for an hour", request.id(), request.purpose());
            return;
        }
        EmailAddress email = new EmailAddress(request.email());
        Account account = accounts.findByEmail(email).orElse(null);
        if (account == null || (request.purpose() == MailPurpose.CONFIRM_EMAIL && account.emailVerified())) {
            return;
        }
        String secret = tokens.refreshToken();
        if (!emailTokens.add(EmailToken.create(request.id(), account.id(), request.purpose(), now), secret)) {
            log.info("Account {} already got {} mails in the last hour", account.id(), EmailToken.MAILS_PER_HOUR);
            return;
        }
        try {
            mails.send(email, request.purpose(), secret);
        } catch (MailRefusedException e) {
            log.warn("A mail to account {} was refused: {}", account.id(), e.getMessage());
            return;
        }
        int today = emailTokens.countSince(now.minus(Duration.ofDays(1)));
        if (today >= WARN_AT_MAILS_PER_DAY) {
            log.warn("{} mails in the last 24 hours; the free plan ends at 100", today);
        }
    }
}
