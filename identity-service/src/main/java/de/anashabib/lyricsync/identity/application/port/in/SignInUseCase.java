package de.anashabib.lyricsync.identity.application.port.in;

import de.anashabib.lyricsync.identity.application.port.in.dto.Credentials;
import de.anashabib.lyricsync.identity.application.port.in.dto.SignedIn;

public interface SignInUseCase {

    SignedIn signIn(Credentials credentials);

    /** A new access token and a new refresh token for a login that is still running. */
    SignedIn renew(String refreshToken);
}
