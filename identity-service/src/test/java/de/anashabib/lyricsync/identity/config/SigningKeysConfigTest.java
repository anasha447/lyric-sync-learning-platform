package de.anashabib.lyricsync.identity.config;

import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import org.junit.jupiter.api.Test;

import java.security.KeyPairGenerator;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SigningKeysConfigTest {

    private final SigningKeysConfig config = new SigningKeysConfig();

    @Test
    void twoKeysCanBeValidAtOnceAndTheFirstOneSigns() throws Exception {
        String current = key(2048);
        String previous = key(2048);
        JWKSet keys = config.signingKeys(current, previous, false);

        assertThat(keys.getKeys()).extracting(JWK::getKeyID).doesNotHaveDuplicates().hasSize(2)
                .startsWith(config.signingKeys(current, "", false).getKeys().getFirst().getKeyID());
    }

    @Test
    void neverStartsWithoutAKeyUnlessThatIsAllowed() {
        assertThatThrownBy(() -> config.signingKeys("", "", false))
                .hasMessageContaining("TOKEN_SIGNING_KEY is missing").hasMessageContaining("openssl");
        assertThat(config.signingKeys("", "", true).getKeys()).hasSize(1);
    }

    @Test
    void refusesAWrongOrShortKeyWithoutRepeatingIt() throws Exception {
        assertThatThrownBy(() -> config.signingKeys("c2VjcmV0", "", false))
                .hasMessageContaining("TOKEN_SIGNING_KEY isn't an RSA private key").hasMessageNotContaining("c2VjcmV0").hasNoCause();
        String weak = key(1024);
        assertThatThrownBy(() -> config.signingKeys(weak, "", false)).hasMessageContaining("too short");
    }

    private static String key(int bits) throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(bits);
        return Base64.getEncoder().encodeToString(generator.generateKeyPair().getPrivate().getEncoded());
    }
}
