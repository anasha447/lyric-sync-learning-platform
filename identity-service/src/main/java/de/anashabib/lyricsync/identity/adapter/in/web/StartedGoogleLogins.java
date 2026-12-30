package de.anashabib.lyricsync.identity.adapter.in.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.core.endpoint.PkceParameterNames;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.web.util.WebUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.Base64;
import java.util.Map;

/**
 * Remembers a started Google login in a cookie of this browser, so the server needs no session. An answer
 * from Google counts only in the browser that asked, or somebody could sign a learner in to a foreign account.
 */
class StartedGoogleLogins implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    private static final String STARTED = StartedGoogleLogins.class.getName();

    private final ClientRegistration google;
    private final AuthCookies cookies;
    private final JsonMapper json;

    StartedGoogleLogins(ClientRegistration google, AuthCookies cookies, JsonMapper json) {
        this.google = google;
        this.cookies = cookies;
        this.json = json;
    }

    record Started(String state, String nonce, String codeVerifier, String returnTo, boolean keepSignedIn) {
    }

    /** What the finished request had started with. Its values come from the browser: they are wishes, not facts. */
    static Started of(HttpServletRequest request) {
        return request.getAttribute(STARTED) instanceof Started started ? started : new Started(null, null, null, "/", true);
    }

    @Override
    public void saveAuthorizationRequest(OAuth2AuthorizationRequest started, HttpServletRequest request, HttpServletResponse response) {
        var values = new Started(started.getState(), started.getAttribute(OidcParameterNames.NONCE),
                started.getAttribute(PkceParameterNames.CODE_VERIFIER), OurPages.orHome(request.getParameter("returnTo")),
                !"false".equals(request.getParameter("keepSignedIn")));
        response.addHeader(HttpHeaders.SET_COOKIE, cookies.googleLogin(
                Base64.getUrlEncoder().withoutPadding().encodeToString(json.writeValueAsBytes(values))));
    }

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        var cookie = WebUtils.getCookie(request, AuthCookies.GOOGLE_LOGIN);
        String state = request.getParameter(OAuth2ParameterNames.STATE);
        if (cookie == null || state == null) {
            return null;
        }
        Started started;
        try {
            started = json.readValue(Base64.getUrlDecoder().decode(cookie.getValue()), Started.class);
        } catch (IllegalArgumentException | JacksonException e) {
            return null;
        }
        if (started == null || !state.equals(started.state()) || started.nonce() == null || started.codeVerifier() == null) {
            return null;
        }
        request.setAttribute(STARTED, started);
        return OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri(google.getProviderDetails().getAuthorizationUri()).clientId(google.getClientId())
                .redirectUri(google.getRedirectUri()).scopes(google.getScopes()).state(state)
                .attributes(all -> all.putAll(Map.of(OAuth2ParameterNames.REGISTRATION_ID, google.getRegistrationId(),
                        OidcParameterNames.NONCE, started.nonce(), PkceParameterNames.CODE_VERIFIER, started.codeVerifier())))
                .build();
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request, HttpServletResponse response) {
        OAuth2AuthorizationRequest started = loadAuthorizationRequest(request);
        response.addHeader(HttpHeaders.SET_COOKIE, cookies.googleLogin(null));
        return started;
    }
}
