package de.anashabib.lyricsync.identity.application.port.out;

import de.anashabib.lyricsync.identity.domain.model.EmailToken;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** It stores only hashes of the tokens. */
public interface EmailTokenStore {

    /**
     * Saves the token, unless the account got too many mails in the last hour. The same id again means that
     * sending failed; it counts once, and only the newest token works.
     */
    boolean add(EmailToken token, String secret);

    Optional<EmailToken> find(String secret, MailPurpose purpose);

    /** False if somebody else was faster. Older links for the same purpose stop working too. */
    boolean use(EmailToken token, Instant now);

    /** Every open link for this purpose stops working. */
    void useAll(UUID accountId, MailPurpose purpose, Instant now);

    int countSince(Instant time);

    void deleteOld(Instant now);
}
