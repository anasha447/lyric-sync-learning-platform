package de.anashabib.lyricsync.identity.application.usecase;

import de.anashabib.lyricsync.identity.application.port.in.ConfirmEmailUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.MailRequested;
import de.anashabib.lyricsync.identity.application.port.in.exception.NotSignedInException;
import de.anashabib.lyricsync.identity.application.port.out.AccountStore;
import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.EmailToken;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
class ConfirmEmailService implements ConfirmEmailUseCase {

    private final MailedLinks links;
    private final RunningLogins running;
    private final AccountStore accounts;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Override
    @Transactional
    public void confirm(String token) {
        Instant now = clock.instant();
        EmailToken link = links.find(token, MailPurpose.CONFIRM_EMAIL, now);
        links.use(link, now);
        accounts.confirmEmail(link.accountId(), now);
    }

    @Override
    @Transactional(noRollbackFor = NotSignedInException.class)
    public void sendAgain(String refreshToken) {
        Instant now = clock.instant();
        Account account = accounts.findById(running.find(refreshToken, now).accountId()).orElseThrow(NotSignedInException::new);
        if (!account.emailVerified()) {
            events.publishEvent(MailRequested.now(account.email().value(), MailPurpose.CONFIRM_EMAIL, now));
        }
    }
}
