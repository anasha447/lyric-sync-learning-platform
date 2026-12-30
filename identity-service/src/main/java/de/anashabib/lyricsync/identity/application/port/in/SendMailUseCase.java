package de.anashabib.lyricsync.identity.application.port.in;

import de.anashabib.lyricsync.identity.application.port.in.dto.MailRequested;

public interface SendMailUseCase {

    /** Throws if the mail service is down; then the same request may come again. */
    void send(MailRequested request);
}
