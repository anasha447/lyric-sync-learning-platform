package de.anashabib.lyricsync.identity.adapter.out.crypto;

import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import de.anashabib.lyricsync.identity.application.port.out.GoogleProofs;
import de.anashabib.lyricsync.identity.config.TokenSettings;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class JwtGoogleProofs implements GoogleProofs {

    /** Not the backend's, so it refuses a proof that somebody sends as an access token. */
    private static final String AUDIENCE = "lyricsync-google";

    private final JwtEncoder encoder;
    private final JwsHeader header;
    private final NimbusJwtDecoder decoder;

    JwtGoogleProofs(JWKSet keys, Clock clock) {
        JWK current = keys.getKeys().getFirst();
        this.encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(current)));
        this.header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(current.getKeyID()).build();
        this.decoder = NimbusJwtDecoder.withJwkSource(new ImmutableJWKSet<>(keys)).jwsAlgorithm(SignatureAlgorithm.RS256).build();
        var age = new JwtTimestampValidator(Duration.ZERO);
        age.setClock(clock);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(age, new JwtClaimValidator<Collection<String>>(
                JwtClaimNames.AUD, audience -> audience != null && audience.contains(AUDIENCE))));
    }

    @Override
    public String create(Proof proof, Instant now) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(TokenSettings.ISSUER).audience(List.of(AUDIENCE))
                .subject(proof.accountId().toString())
                .claim("google", proof.googleId()).claim("keep", proof.keepSignedIn())
                .issuedAt(now).expiresAt(now.plus(TokenSettings.GOOGLE_STEP_LIFETIME))
                .build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    @Override
    public Optional<Proof> read(String text) {
        try {
            var jwt = decoder.decode(text);
            return Optional.of(new Proof(UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("google"), jwt.getClaimAsBoolean("keep")));
        } catch (JwtException e) {
            return Optional.empty();
        }
    }
}
