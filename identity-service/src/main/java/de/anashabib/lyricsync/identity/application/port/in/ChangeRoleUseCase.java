package de.anashabib.lyricsync.identity.application.port.in;

import de.anashabib.lyricsync.identity.domain.model.enums.Role;

public interface ChangeRoleUseCase {

    /** Works from the next renewal of the access token on, so after 15 minutes at most. */
    void changeRole(String email, Role role);
}
