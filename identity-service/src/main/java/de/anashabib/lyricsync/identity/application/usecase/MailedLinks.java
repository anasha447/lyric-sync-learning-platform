package de.anashabib.lyricsync.identity.application.usecase;

import de.anashabib.lyricsync.identity.application.port.in.exception.LinkNotValidException;
import de.anashabib.lyricsync.identity.application.port.out.EmailTokenStore;
import de.anashabib.lyricsync.identity.domain.model.EmailToken;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
class MailedLinks {

    private final EmailTokenStore emailTokens;

    /** Doesn't use it up yet, so a refused password doesn't cost the learner the link. */
    EmailToken find(String token, MailPurpose purpose, Instant now) {
        EmailToken link = emailTokens.find(token, purpose)
                .orElseThrow(() -> new LinkNotValidException("This link isn't complete, or it is very old. Ask for a new one."));
        if (link.isUsed()) {
            throw alreadyUsed();
        }
        if (link.isOver(now)) {
            throw new LinkNotValidException("This link is too old. Ask for a new one.");
        }
        return link;
    }

    void use(EmailToken link, Instant now) {
        if (!emailTokens.use(link, now)) {
            throw alreadyUsed();
        }
    }

    private static LinkNotValidException alreadyUsed() {
        return new LinkNotValidException("This link was already used.");
    }
}
