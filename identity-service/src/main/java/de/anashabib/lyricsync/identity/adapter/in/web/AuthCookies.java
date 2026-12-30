package de.anashabib.lyricsync.identity.adapter.in.web;

import de.anashabib.lyricsync.identity.application.port.in.dto.SignedIn;
import de.anashabib.lyricsync.identity.config.TokenSettings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Our two cookies, and two short ones for the way to Google and back. Without "Keep me signed in" they have no age, so the browser drops them when it closes. */
@Component
public class AuthCookies {

    public static final String ACCESS = "access_token";
    public static final String REFRESH = "refresh_token";
    static final String GOOGLE_LOGIN = "google_login";
    static final String GOOGLE_PROOF = "google_proof";
    /** The access token goes to the whole API; the refresh token only to this service. */
    private static final String ACCESS_PATH = "/api";
    private static final String REFRESH_PATH = "/api/auth";
    private static final String GOOGLE_PATH = "/api/auth/google";
    private static final Duration UNTIL_THE_BROWSER_CLOSES = Duration.ofSeconds(-1);

    private final boolean secure;

    AuthCookies(@Value("${app.cookies.secure}") boolean secure) {
        this.secure = secure;
    }

    HttpHeaders of(SignedIn signedIn) {
        boolean keep = signedIn.login().keepSignedIn();
        return headers(
                cookie(ACCESS, signedIn.accessToken(), ACCESS_PATH, keep ? TokenSettings.ACCESS_TOKEN_LIFETIME : UNTIL_THE_BROWSER_CLOSES),
                cookie(REFRESH, signedIn.refreshToken(), REFRESH_PATH, keep ? signedIn.login().lifetime() : UNTIL_THE_BROWSER_CLOSES));
    }

    /** Deletes both. */
    public HttpHeaders none() {
        return headers(cookie(ACCESS, "", ACCESS_PATH, Duration.ZERO), cookie(REFRESH, "", REFRESH_PATH, Duration.ZERO));
    }

    /** @param value null deletes it */
    String googleLogin(String value) {
        return google(GOOGLE_LOGIN, value);
    }

    /** @param value null deletes it */
    String googleProof(String value) {
        return google(GOOGLE_PROOF, value);
    }

    private String google(String name, String value) {
        return cookie(name, value == null ? "" : value, GOOGLE_PATH, value == null ? Duration.ZERO : TokenSettings.GOOGLE_STEP_LIFETIME).toString();
    }

    private ResponseCookie cookie(String name, String value, String path, Duration age) {
        return ResponseCookie.from(name, value).path(path).maxAge(age).httpOnly(true).secure(secure).sameSite("Lax").build();
    }

    private static HttpHeaders headers(ResponseCookie... cookies) {
        HttpHeaders headers = new HttpHeaders();
        for (ResponseCookie cookie : cookies) {
            headers.add(HttpHeaders.SET_COOKIE, cookie.toString());
        }
        return headers;
    }
}
