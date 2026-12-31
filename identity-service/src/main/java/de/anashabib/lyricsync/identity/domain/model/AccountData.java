package de.anashabib.lyricsync.identity.domain.model;

import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;
import de.anashabib.lyricsync.identity.domain.model.enums.Role;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Everything we store about an account, for the person it belongs to. Passwords and tokens are only there as
 * hashes, which tell nobody anything, so they are left out.
 *
 * @param emailConfirmedAt null if it isn't confirmed
 * @param googleId         Google's id of this person; null without Google
 */
public record AccountData(UUID id, String email, Instant emailConfirmedAt, Role role, Instant createdAt, boolean hasPassword,
                          String googleId, List<RunningLogin> logins, List<SentMail> mails) {

    public record RunningLogin(Instant startedAt, Instant endsAt, boolean keepSignedIn) {
    }

    public record SentMail(MailPurpose purpose, Instant sentAt) {
    }
}
