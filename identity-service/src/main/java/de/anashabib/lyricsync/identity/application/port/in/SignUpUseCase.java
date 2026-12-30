package de.anashabib.lyricsync.identity.application.port.in;

import de.anashabib.lyricsync.identity.application.port.in.dto.Credentials;
import de.anashabib.lyricsync.identity.application.port.in.dto.SignedIn;

public interface SignUpUseCase {

    /** Creates the account and signs in at once; the email address is confirmed later. */
    SignedIn signUp(Credentials credentials);
}
