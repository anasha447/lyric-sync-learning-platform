package de.anashabib.lyricsync.identity.application.port.out;

import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.enums.Role;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AccountStore {

    /** False if the email address already has an account; then nothing is saved. */
    boolean add(Account account);

    Optional<Account> findByEmail(EmailAddress email);

    Optional<Account> findById(UUID id);

    void changePassword(UUID id, String passwordHash);

    /** Keeps the first time if it was already confirmed. */
    void confirmEmail(UUID id, Instant now);

    boolean changeRole(EmailAddress email, Role role);
}
