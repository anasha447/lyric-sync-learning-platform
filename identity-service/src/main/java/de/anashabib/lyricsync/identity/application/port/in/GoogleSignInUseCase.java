package de.anashabib.lyricsync.identity.application.port.in;

import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleSignIn;
import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleUser;
import de.anashabib.lyricsync.identity.application.port.in.dto.SignedIn;

public interface GoogleSignInUseCase {

    /** Signs in, and creates the account if this person has none. */
    GoogleSignIn signIn(GoogleUser user, boolean keepSignedIn);

    /** Connects Google with the account from the proof, and signs in. */
    SignedIn connect(String proof, String password);
}
