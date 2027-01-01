package de.anashabib.lyricsync.identity.application.port.out;

import de.anashabib.lyricsync.identity.application.port.out.exception.MailRefusedException;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;

public interface MailSender {

    /**
     * Any other exception means: try again later.
     *
     * @param secret the token that belongs into the link
     * @throws MailRefusedException if this mail can never be sent
     */
    void send(EmailAddress to, MailPurpose purpose, String secret);
}
