package de.anashabib.lyricsync.identity.adapter.in.web;

import de.anashabib.lyricsync.identity.application.port.in.GoogleSignInUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleSignIn;
import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleUser;
import de.anashabib.lyricsync.identity.application.port.in.exception.GoogleEmailNotConfirmedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * The browser comes back from Google. It is a page and not a script that waits here, so every answer is a
 * redirect: to where the learner was, or to /login?google=connect, cancelled, unconfirmed or failed.
 */
@Slf4j
@Component
class GoogleReturn implements AuthenticationSuccessHandler, AuthenticationFailureHandler {

    private final GoogleSignInUseCase google;
    private final AuthCookies cookies;
    private final String site;

    GoogleReturn(GoogleSignInUseCase google, AuthCookies cookies, @Value("${app.site}") String site) {
        this.google = google;
        this.cookies = cookies;
        this.site = site;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication who) throws IOException {
        var started = StartedGoogleLogins.of(request);
        var user = (OidcUser) who.getPrincipal();
        try {
            switch (google.signIn(new GoogleUser(user.getSubject(), user.getEmail(), Boolean.TRUE.equals(user.getEmailVerified())), started.keepSignedIn())) {
                case GoogleSignIn.Done done -> {
                    cookies.of(done.signedIn()).forEach((name, values) -> values.forEach(value -> response.addHeader(name, value)));
                    response.sendRedirect(site + OurPages.orHome(started.returnTo()));
                }
                case GoogleSignIn.PasswordNeeded needed -> {
                    response.addHeader(HttpHeaders.SET_COOKIE, cookies.googleProof(needed.proof()));
                    toLogin(request, response, "connect");
                }
            }
        } catch (GoogleEmailNotConfirmedException e) {
            toLogin(request, response, "unconfirmed");
        } catch (RuntimeException e) {
            log.error("The Google login couldn't be finished", e);
            toLogin(request, response, "failed");
        }
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response, AuthenticationException e) throws IOException {
        boolean cancelled = e instanceof OAuth2AuthenticationException oauth && OAuth2ErrorCodes.ACCESS_DENIED.equals(oauth.getError().getErrorCode());
        if (!cancelled) {
            String code = e instanceof OAuth2AuthenticationException oauth ? oauth.getError().getErrorCode() : e.getClass().getSimpleName();
            log.warn("Google login failed: {}: {}", code, e.getMessage()); // the message has no code, token or secret in it
        }
        toLogin(request, response, cancelled ? "cancelled" : "failed");
    }

    private void toLogin(HttpServletRequest request, HttpServletResponse response, String reason) throws IOException {
        String returnTo = OurPages.orHome(StartedGoogleLogins.of(request).returnTo());
        response.sendRedirect(site + "/login?google=" + reason + "&returnTo=" + URLEncoder.encode(returnTo, StandardCharsets.UTF_8));
    }
}
