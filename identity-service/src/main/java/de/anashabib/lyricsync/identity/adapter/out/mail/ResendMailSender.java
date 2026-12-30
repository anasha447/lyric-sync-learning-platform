package de.anashabib.lyricsync.identity.adapter.out.mail;

import de.anashabib.lyricsync.identity.application.port.out.MailSender;
import de.anashabib.lyricsync.identity.application.port.out.exception.MailRefusedException;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;

/** https://resend.com/docs/api-reference/emails/send-email */
@RequiredArgsConstructor
class ResendMailSender implements MailSender {

    private final RestClient http;
    private final String from;
    private final String site;

    record Mail(String from, List<String> to, String subject, String text, String html) {
    }

    @Override
    public void send(EmailAddress to, MailPurpose purpose, String secret) {
        MailText mail = MailText.of(purpose, site, secret);
        try {
            http.post().uri("/emails").contentType(MediaType.APPLICATION_JSON)
                    .body(new Mail(from, List.of(to.value()), mail.subject(), mail.text(), mail.html()))
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.BadRequest | HttpClientErrorException.UnprocessableContent e) {
            // only the status: the answer can repeat the address. A wrong key (401, 403) or a full quota (429)
            // isn't the fault of this mail, so those are tried again
            throw new MailRefusedException("Resend answered " + e.getStatusCode().value());
        }
    }
}
