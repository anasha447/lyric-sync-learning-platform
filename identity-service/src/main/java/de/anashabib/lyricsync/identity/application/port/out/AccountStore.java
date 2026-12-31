package de.anashabib.lyricsync.identity.application.port.out;

import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.enums.Role;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AccountStore {

    /** False if the email address or the Google user already has an account; then nothing is saved. */
    boolean add(Account account);

    Optional<Account> findByEmail(EmailAddress email);

    Optional<Account> findById(UUID id);

    Optional<Account> findByGoogleId(String googleId);

    /** False if this Google user already belongs to another account. */
    boolean connectGoogle(UUID id, String googleId);

    void changePassword(UUID id, String passwordHash);

    /** Keeps the first time if it was already confirmed. */
    void confirmEmail(UUID id, Instant now);

    /** With its logins and mails. False if it is already gone. */
    boolean delete(UUID id);

    boolean changeRole(EmailAddress email, Role role);
}
