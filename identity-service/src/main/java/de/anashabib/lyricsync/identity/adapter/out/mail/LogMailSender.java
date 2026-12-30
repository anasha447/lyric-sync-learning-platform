package de.anashabib.lyricsync.identity.adapter.out.mail;

import de.anashabib.lyricsync.identity.application.port.out.MailSender;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Only for developing: writes the mail to the log, so nobody needs a key. */
@Slf4j
@RequiredArgsConstructor
class LogMailSender implements MailSender {

    private final String site;

    @Override
    public void send(EmailAddress to, MailPurpose purpose, String secret) {
        MailText mail = MailText.of(purpose, site, secret);
        log.info("Mail to {}: {}\n{}", to.value(), mail.subject(), mail.text());
    }
}
