package de.anashabib.lyricsync.identity.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** The keys come from the environment, never from the repository. The first one signs; both are published. */
@Slf4j
@Configuration
public class SigningKeysConfig {

    private static final int BITS = 2048;

    @Bean
    JWKSet signingKeys(@Value("${app.tokens.signing-key}") String signingKey,
                       @Value("${app.tokens.previous-key}") String previousKey,
                       @Value("${app.tokens.allow-temporary-key}") boolean allowTemporaryKey) {
        List<JWK> keys = new ArrayList<>();
        if (!signingKey.isBlank()) {
            keys.add(read(signingKey, "TOKEN_SIGNING_KEY"));
        } else if (allowTemporaryKey) {
            log.warn("No TOKEN_SIGNING_KEY: using a new key that lasts until the next start");
            keys.add(temporary());
        } else {
            throw new IllegalStateException("TOKEN_SIGNING_KEY is missing. Make one with: "
                    + "openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 | openssl pkcs8 -topk8 -nocrypt -outform DER | base64 -w0");
        }
        if (!previousKey.isBlank()) {
            keys.add(read(previousKey, "TOKEN_PREVIOUS_KEY"));
        }
        return new JWKSet(keys);
    }

    private static JWK read(String text, String name) {
        try {
            KeyFactory rsa = KeyFactory.getInstance("RSA");
            var key = (RSAPrivateCrtKey) rsa.generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(text.strip())));
            if (key.getModulus().bitLength() < BITS) {
                throw new IllegalStateException(name + " is too short: it needs at least " + BITS + " bits");
            }
            return jwk((RSAPublicKey) rsa.generatePublic(new RSAPublicKeySpec(key.getModulus(), key.getPublicExponent())), key);
        } catch (GeneralSecurityException | IllegalArgumentException | ClassCastException e) {
            // without the cause: its message could repeat a part of the key
            throw new IllegalStateException(name + " isn't an RSA private key (PKCS#8, DER, in one line of Base64)");
        }
    }

    private static JWK temporary() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(BITS);
            var pair = generator.generateKeyPair();
            return jwk((RSAPublicKey) pair.getPublic(), (RSAPrivateCrtKey) pair.getPrivate());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Every Java can make RSA keys", e);
        }
    }

    private static JWK jwk(RSAPublicKey publicKey, RSAPrivateCrtKey privateKey) {
        try {
            // the id is a fingerprint of the key, so a new key gets a new id by itself
            return new RSAKey.Builder(publicKey).privateKey(privateKey)
                    .keyUse(KeyUse.SIGNATURE).algorithm(JWSAlgorithm.RS256).keyIDFromThumbprint().build();
        } catch (JOSEException e) {
            throw new IllegalStateException("The id of a signing key can't be computed", e);
        }
    }
}
