package de.anashabib.lyricsync.identity.adapter.out.crypto;

import de.anashabib.lyricsync.identity.application.port.out.PasswordHasher;
import de.anashabib.lyricsync.identity.domain.password.PasswordRule;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
class BCryptPasswordHasher implements PasswordHasher {

    private static final int STRENGTH = 12; // 2^12 rounds: slow for somebody who tries millions of passwords

    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(STRENGTH);
    private final String nobody = bcrypt.encode("nobody has this password");

    @Override
    public String hash(String password) {
        return bcrypt.encode(password);
    }

    @Override
    public boolean matches(String password, String hash) {
        // BCrypt can't take a longer one, and nobody can have it either; still, use the same time
        String checked = PasswordRule.isTooLong(password) ? "too long" : password;
        return bcrypt.matches(checked, hash == null ? nobody : hash) && hash != null && !PasswordRule.isTooLong(password);
    }
}
