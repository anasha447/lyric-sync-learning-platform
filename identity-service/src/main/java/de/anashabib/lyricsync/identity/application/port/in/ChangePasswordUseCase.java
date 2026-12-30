package de.anashabib.lyricsync.identity.application.port.in;

import de.anashabib.lyricsync.identity.application.port.in.dto.NewPassword;
import de.anashabib.lyricsync.identity.application.port.in.dto.SignedIn;

public interface ChangePasswordUseCase {

    /** Never tells whether the address has an account. */
    void forgot(String email);

    /** Sets a new password with the link from the mail, ends every login and starts a new one. */
    SignedIn reset(NewPassword request);

    /** Ends every other login; this one goes on. */
    void change(String refreshToken, String currentPassword, String newPassword);
}
