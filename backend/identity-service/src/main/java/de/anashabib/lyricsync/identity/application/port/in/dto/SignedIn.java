package de.anashabib.lyricsync.identity.application.port.in.dto;

import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.Login;

public record SignedIn(Account account, Login login, String accessToken, String refreshToken) {

    @Override
    public String toString() {
        return "SignedIn[account=" + account.id() + "]";
    }
}
