package de.anashabib.lyricsync.identity.adapter.out.crypto;

import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import de.anashabib.lyricsync.identity.application.port.out.TokenIssuer;
import de.anashabib.lyricsync.identity.config.TokenSettings;
import de.anashabib.lyricsync.identity.domain.model.Account;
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

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class JwtTokenIssuer implements TokenIssuer {

    private static final int REFRESH_TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();
    private final JwtEncoder encoder;
    private final JwsHeader header;
    private final NimbusJwtDecoder decoder;

    JwtTokenIssuer(JWKSet keys, Clock clock) {
        JWK current = keys.getKeys().getFirst(); // a second one is only there to be checked against
        this.encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(current)));
        this.header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(current.getKeyID()).build();
        this.decoder = NimbusJwtDecoder.withJwkSource(new ImmutableJWKSet<>(keys)).jwsAlgorithm(SignatureAlgorithm.RS256).build();
        var age = new JwtTimestampValidator(Duration.ZERO);
        age.setClock(clock);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(age, new JwtClaimValidator<Collection<String>>(
                JwtClaimNames.AUD, audience -> audience != null && audience.contains(TokenSettings.AUDIENCE))));
    }

    @Override
    public String accessToken(Account account, Instant now) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(TokenSettings.ISSUER)
                .audience(List.of(TokenSettings.AUDIENCE))
                .subject(account.id().toString())
                .claim("role", account.role().name())
                .issuedAt(now)
                .expiresAt(now.plus(TokenSettings.ACCESS_TOKEN_LIFETIME))
                .build(); // anybody who has the token can read it, so the email address isn't in here
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    @Override
    public Optional<UUID> accountOf(String accessToken) {
        try {
            return Optional.of(UUID.fromString(decoder.decode(accessToken).getSubject()));
        } catch (JwtException e) {
            return Optional.empty();
        }
    }

    @Override
    public String refreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
