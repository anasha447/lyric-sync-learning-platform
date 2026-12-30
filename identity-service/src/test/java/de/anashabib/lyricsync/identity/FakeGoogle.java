package de.anashabib.lyricsync.identity;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.function.Consumer;

/** Answers like Google's token and key addresses, and signs with its own key. The page to choose an account is left out. */
public class FakeGoogle implements AutoCloseable {

    public static final String ISSUER = "https://accounts.google.com";
    public static final String CLIENT = "test-client";

    private final HttpServer server;
    private final RSAKey key;
    private JWTClaimsSet.Builder person;
    private RSAKey signWith;
    private int status;
    /** The form that our service sent last. */
    public Map<String, String> asked = Map.of();

    public FakeGoogle() {
        try {
            key = new RSAKeyGenerator(2048).keyID("google-1").generate();
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (JOSEException | IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/keys", exchange -> answer(exchange, 200, new JWKSet(key.toPublicJWK()).toString()));
        server.createContext("/token", exchange -> {
            String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            asked = UriComponentsBuilder.fromUriString("?" + form).build().getQueryParams().toSingleValueMap();
            answer(exchange, status, status == 200 ? """
                    {"access_token": "google-secret", "token_type": "Bearer", "expires_in": 3599, "scope": "openid email", "id_token": "%s"}"""
                    .formatted(signed()) : "{\"error\": \"invalid_grant\"}");
        });
        server.start();
    }

    /** Somebody has chosen this account. */
    public void chosen(String id, String email, boolean confirmed, String nonce, Consumer<JWTClaimsSet.Builder> change) {
        Instant now = Instant.now();
        person = new JWTClaimsSet.Builder().issuer(ISSUER).audience(CLIENT).subject(id)
                .claim("email", email).claim("email_verified", confirmed).claim("nonce", nonce)
                .issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(3600)));
        change.accept(person);
        signWith = key;
        status = 200;
    }

    public void signsWithAForeignKey() throws JOSEException {
        signWith = new RSAKeyGenerator(2048).keyID("google-1").generate();
    }

    public void isBroken() {
        status = 400;
    }

    public String address(String path) {
        return "http://localhost:" + server.getAddress().getPort() + path;
    }

    private String signed() {
        try {
            var token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(signWith.getKeyID()).build(), person.build());
            token.sign(new RSASSASigner(signWith));
            return token.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void answer(HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
