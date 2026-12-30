package de.anashabib.lyricsync.identity.application.port.out;

import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.enums.Role;

import java.util.Optional;
import java.util.UUID;

public interface AccountStore {

    /** False if the email address already has an account; then nothing is saved. */
    boolean add(Account account);

    Optional<Account> findByEmail(EmailAddress email);

    Optional<Account> findById(UUID id);

    boolean changeRole(EmailAddress email, Role role);
}
