package de.anashabib.lyricsync.learning.application.port.out;

import de.anashabib.lyricsync.learning.application.port.in.exception.AccountDeletedException;
import de.anashabib.lyricsync.learning.application.port.out.exception.AccountServiceDownException;

import java.util.Map;

/** What the identity-service stores about somebody. We pass it on without looking into it. */
public interface AccountData {

    /**
     * @throws AccountDeletedException     if the account is gone
     * @throws AccountServiceDownException if there is no answer
     */
    Map<String, Object> of(String accessToken);
}
