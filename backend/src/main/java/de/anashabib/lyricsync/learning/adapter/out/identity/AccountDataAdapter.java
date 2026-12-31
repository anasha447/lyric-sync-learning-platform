package de.anashabib.lyricsync.learning.adapter.out.identity;

import de.anashabib.lyricsync.learning.application.port.in.exception.AccountDeletedException;
import de.anashabib.lyricsync.learning.application.port.out.AccountData;
import lombok.RequiredArgsConstructor;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
class AccountDataAdapter implements AccountData {

    private final IdentityClient identity;

    @Override
    public Map<String, Object> of(String accessToken) {
        return identity.get(accessToken, new ParameterizedTypeReference<Map<String, Object>>() { }, "/api/auth/account")
                .orElseThrow(AccountDeletedException::new);
    }
}
