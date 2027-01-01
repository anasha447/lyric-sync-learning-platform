package de.anashabib.lyricsync;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import jakarta.servlet.http.Cookie;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import java.util.function.UnaryOperator;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** Plays the identity-service: signs login tokens the way it does, and serves the public key for them. */
public final class TestLogin {

    public static final String OUR_SITE = "http://localhost";
    private static final RSAKey KEY = newKey();
    private static final HttpServer SERVER = serveKeys();
    private static final List<String> QUESTIONS = new CopyOnWriteArrayList<>();
    private static volatile Account account = new Account(200, "{}");

    private TestLogin() {
    }

    private record Account(int status, String json) {
    }

    /** What the backend asked the identity-service since then, except for the keys. */
    public static List<String> questions() {
        return QUESTIONS;
    }

    /** What the identity-service says about accounts, to any token and for every address below /api/auth/account. */
    public static void accountIs(int status, String json) {
        account = new Account(status, json);
    }

    public static String keysUrl() {
        return "http://localhost:" + SERVER.getAddress().getPort() + "/jwks.json";
    }

    /** Signed in on our own site. */
    public static RequestPostProcessor as(UUID accountId, String role) {
        return with(token(accountId, role));
    }

    public static RequestPostProcessor with(String token) {
        return request -> {
            request.setCookies(new Cookie("access_token", token));
            request.addHeader("Origin", OUR_SITE);
            return request;
        };
    }

    public static String token(UUID accountId, String role) {
        return token(accountId, role, claims -> claims, KEY);
    }

    public static String token(UUID accountId, String role, UnaryOperator<JWTClaimsSet.Builder> change, RSAKey key) {
        Instant now = Instant.now();
        var claims = new JWTClaimsSet.Builder().issuer("lyricsync-identity").audience("lyricsync").subject(accountId.toString())
                .claim("role", role).issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(900)));
        try {
            SignedJWT token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(),
                    change.apply(claims).build());
            token.sign(new RSASSASigner(key));
            return token.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    static RSAKey ourKey() {
        return KEY;
    }

    static RSAKey newKey() {
        try {
            return new RSAKeyGenerator(2048).keyIDFromThumbprint(true).generate();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    private static HttpServer serveKeys() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            byte[] keys = new JWKSet(KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            server.createContext("/jwks.json", exchange -> {
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, keys.length);
                exchange.getResponseBody().write(keys);
                exchange.close();
            });
            server.createContext("/api/auth/account", exchange -> {
                QUESTIONS.add(exchange.getRequestURI().toString());
                Account answer = account;
                byte[] body = answer.json().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(answer.status(), body.length == 0 ? -1 : body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** For tests about songs, not about logins: every request comes from an admin. */
    @TestConfiguration(proxyBeanMethods = false)
    public static class AsAdmin {

        @Bean
        MockMvcBuilderCustomizer everyRequestFromAnAdmin() {
            return mockMvc -> mockMvc.defaultRequest(get("/")
                    .cookie(new Cookie("access_token", token(UUID.randomUUID(), "ADMIN")))
                    .header("Origin", OUR_SITE));
        }
    }
}
