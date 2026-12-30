package de.anashabib.lyricsync.identity.application.usecase;

import de.anashabib.lyricsync.identity.application.port.in.exception.NotSignedInException;
import de.anashabib.lyricsync.identity.application.port.out.LoginStore;
import de.anashabib.lyricsync.identity.domain.model.Login;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Finds the login that a refresh token belongs to, and ends it if the token was copied. */
@Slf4j
@Component
@RequiredArgsConstructor
class RunningLogins {

    private final LoginStore logins;

    @Transactional(noRollbackFor = NotSignedInException.class) // ending a stolen login must be saved
    public Login find(String refreshToken, Instant now) {
        LoginStore.Found found = logins.findAndLock(refreshToken).orElseThrow(NotSignedInException::new);
        Login login = found.login();
        if (Login.isStolen(found.replacedAt(), now)) {
            // we can't know who of the two is the thief, so both have to sign in again
            log.warn("A used refresh token came again; ended login {} of account {}", login.id(), login.accountId());
            logins.end(login.id());
            throw new NotSignedInException();
        }
        if (login.isOver(now)) {
            logins.end(login.id());
            throw new NotSignedInException();
        }
        return login;
    }
}
