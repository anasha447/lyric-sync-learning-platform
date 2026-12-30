package de.anashabib.lyricsync.identity.adapter.in.web.dto;

import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.enums.Role;

public record AccountResponse(String email, boolean emailVerified, Role role) {

    public static AccountResponse of(Account account) {
        return new AccountResponse(account.email().value(), account.emailVerified(), account.role());
    }
}
