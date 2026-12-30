package de.anashabib.lyricsync.identity.adapter.in.event;

import de.anashabib.lyricsync.identity.application.port.in.SendMailUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.MailRequested;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Sends mails in the background, after the request was saved. If it throws, the outbox tries again every minute. */
@Component
@RequiredArgsConstructor
class MailRequestListener {

    private final SendMailUseCase mails;

    @Async
    @TransactionalEventListener
    public void on(MailRequested request) {
        mails.send(request);
    }
}
