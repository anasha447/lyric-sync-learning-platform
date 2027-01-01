package de.anashabib.lyricsync.identity.application.usecase;

import de.anashabib.lyricsync.identity.application.port.in.ChangeRoleUseCase;
import de.anashabib.lyricsync.identity.application.port.out.AccountStore;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.enums.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
class ChangeRoleService implements ChangeRoleUseCase {

    private final AccountStore accounts;

    @Override
    public void changeRole(String email, Role role) {
        boolean changed = EmailAddress.of(email).map(address -> accounts.changeRole(address, role)).orElse(false);
        if (!changed) {
            throw new IllegalArgumentException("No account has the email address \"" + email + "\". Sign up with it first.");
        }
        log.info("{} is now {}", email, role);
    }
}
