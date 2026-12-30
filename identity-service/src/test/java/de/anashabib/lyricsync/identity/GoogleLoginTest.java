package de.anashabib.lyricsync.identity;

import com.nimbusds.jwt.JWTClaimsSet;
import de.anashabib.lyricsync.identity.application.port.in.GoogleSignInUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleSignIn;
import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleUser;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class GoogleLoginTest {

    private static final String SITE = "http://localhost:5173";
    private static final String EMAIL = "anna@example.com";
    private static final String PASSWORD = "lindenbaum42";
    private static final String ANNA = "google-anna";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired MovableClock clock;
    @Autowired RabbitTemplate rabbit;
    @Autowired FakeGoogle google;
    @Autowired GoogleSignInUseCase service;

    @BeforeEach
    void empty() {
        jdbc.update("DELETE FROM identity.account");
        jdbc.update("DELETE FROM identity.login_attempt");
        while (rabbit.receive("learning.account-created") != null) {
            // left over from an earlier test
        }
    }

    // ---- the way to Google

    @Test
    void theButtonLeadsToGoogleAndAsksOnlyForTheAddress() throws Exception {
        var start = start("");
        assertThat(start.response.getRedirectedUrl()).startsWith("https://accounts.google.com/o/oauth2/v2/auth?");
        assertThat(start.query).containsEntry("client_id", FakeGoogle.CLIENT).containsEntry("response_type", "code")
                .containsEntry("scope", "openid email").containsEntry("code_challenge_method", "S256")
                .containsEntry("redirect_uri", SITE + "/api/auth/google/callback").containsKeys("state", "nonce", "code_challenge");
        assertThat(start.response.getHeader("Set-Cookie")).startsWith("google_login=")
                .contains("Path=/api/auth/google;", "Max-Age=600;", "Secure", "HttpOnly", "SameSite=Lax");
    }

    @Test
    void thePageCanAskWhetherToShowTheButton() throws Exception {
        assertThat(mockMvc.perform(get("/api/auth/options")).andReturn().getResponse().getContentAsString()).isEqualTo("{\"google\":true}");
    }

    // ---- a new person

    @Test
    void aNewPersonGetsAConfirmedAccountAndTheSameTwoCookies() throws Exception {
        var response = comeBack(start("?returnTo=/songs/sowieso?line=3"), ANNA, EMAIL);

        assertThat(response.getRedirectedUrl()).isEqualTo(SITE + "/songs/sowieso?line=3");
        assertThat(response.getHeaders("Set-Cookie")).anyMatch(c -> c.startsWith("access_token=ey") && c.contains("Max-Age=900"))
                .anyMatch(c -> c.startsWith("refresh_token=") && c.contains("Max-Age=2160000"))
                .anyMatch(c -> c.startsWith("google_login=;") && c.contains("Max-Age=0"));
        assertThat(refresh(response).getContentAsString()).isEqualTo("{\"email\":\"anna@example.com\",\"emailVerified\":true,\"role\":\"MEMBER\"}");
        assertThat(jdbc.queryForMap("SELECT google_id, password_hash FROM identity.account")).containsEntry("google_id", ANNA).containsEntry("password_hash", null);
    }

    @Test
    void theBackendIsToldAndNoConfirmationMailIsSent() throws Exception {
        comeBack(start(""), ANNA, EMAIL);

        var message = rabbit.receive("learning.account-created", 10_000);
        assertThat(message).isNotNull();
        assertThat(json.readTree(message.getBody()).at("/emailVerified").asBoolean()).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM identity.event_publication WHERE event_type LIKE '%MailRequested'", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM identity.email_token", Integer.class)).isZero();
    }

    @Test
    void theAnswerFromGoogleIsUsedLikeGoogleWantsIt() throws Exception {
        var start = start("");
        comeBack(start, ANNA, EMAIL);

        assertThat(google.asked).containsEntry("grant_type", "authorization_code").containsEntry("code", "code-1");
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(google.asked.get("code_verifier").getBytes(StandardCharsets.US_ASCII));
        assertThat(Base64.getUrlEncoder().withoutPadding().encodeToString(hash)).isEqualTo(start.query.get("code_challenge"));
    }

    @Test
    void withoutKeepMeSignedInTheBrowserForgetsTheLogin() throws Exception {
        var response = comeBack(start("?keepSignedIn=false"), ANNA, EMAIL);
        assertThat(response.getHeaders("Set-Cookie")).filteredOn(c -> c.startsWith("refresh_token=")).singleElement()
                .satisfies(cookie -> assertThat(cookie).doesNotContain("Max-Age"));
    }

    // ---- coming back

    @Test
    void aPersonIsFoundByGooglesIdAlsoWithANewAddress() throws Exception {
        comeBack(start(""), ANNA, EMAIL);
        comeBack(start(""), ANNA, "new-address@example.com");

        assertThat(accounts()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT email FROM identity.account", String.class)).isEqualTo(EMAIL);
    }

    @Test
    void theNextOwnerOfAnAddressDoesNotGetTheOldAccount() throws Exception {
        comeBack(start(""), ANNA, EMAIL);
        var response = comeBack(start(""), "google-somebody-else", EMAIL);

        assertThat(response.getRedirectedUrl()).isEqualTo(SITE + "/login?google=connect&returnTo=%2F");
        assertNotSignedIn(response);
        assertThat(connect(response, PASSWORD).getStatus()).as("the account has no password").isEqualTo(401);
    }

    @Test
    void twoSignInsAtTheSameMomentMakeOneAccount() throws Exception {
        try (var pool = Executors.newFixedThreadPool(4)) {
            Callable<GoogleSignIn> signIn = () -> service.signIn(new GoogleUser(ANNA, EMAIL, true), true);
            for (var answer : pool.invokeAll(Collections.nCopies(4, signIn))) {
                assertThat(answer.get()).isInstanceOf(GoogleSignIn.Done.class);
            }
        }
        assertThat(accounts()).isEqualTo(1);
    }

    // ---- an address that already has an account

    @Test
    void anExistingAccountAsksForItsPasswordOnce() throws Exception {
        signUp();
        UUID id = jdbc.queryForObject("SELECT id FROM identity.account", UUID.class);
        var back = comeBack(start("?returnTo=/vocabulary"), ANNA, EMAIL);

        assertThat(back.getRedirectedUrl()).isEqualTo(SITE + "/login?google=connect&returnTo=%2Fvocabulary");
        assertNotSignedIn(back);
        assertThat(jdbc.queryForObject("SELECT google_id FROM identity.account", String.class)).isNull();

        var connected = connect(back, PASSWORD);
        assertThat(connected.getStatus()).isEqualTo(200);
        assertThat(connected.getContentAsString()).contains("\"emailVerified\":true");
        assertThat(connected.getHeaders("Set-Cookie")).anyMatch(c -> c.startsWith("google_proof=;"));

        var next = comeBack(start(""), ANNA, EMAIL);
        assertThat(next.getRedirectedUrl()).isEqualTo(SITE + "/");
        assertThat(jdbc.queryForObject("SELECT id FROM identity.account", UUID.class)).isEqualTo(id);
    }

    @Test
    void aWrongPasswordConnectsNothingAndHasTheSameLimitAsTheLogin() throws Exception {
        signUp();
        var back = comeBack(start(""), ANNA, EMAIL);
        for (int i = 0; i < 3; i++) {
            assertThat(connect(back, "wrongwrong11").getStatus()).isEqualTo(401);
        }
        assertThat(connect(back, PASSWORD).getStatus()).isEqualTo(429);
        assertThat(jdbc.queryForObject("SELECT google_id FROM identity.account", String.class)).isNull();
    }

    @Test
    void theQuestionForThePasswordIsOverAfterTenMinutes() throws Exception {
        signUp();
        var back = comeBack(start(""), ANNA, EMAIL);
        clock.pass(Duration.ofMinutes(11));
        assertThat(connect(back, PASSWORD).getStatus()).isEqualTo(410);
    }

    @Test
    void anAccessTokenIsNoProof() throws Exception {
        String access = signUp().getCookie("access_token").getValue();
        assertThat(connect(new Cookie("google_proof", access), PASSWORD).getStatus()).isEqualTo(410);
        assertThat(connect(new Cookie("google_proof", "nonsense"), PASSWORD).getStatus()).isEqualTo(410);
    }

    // ---- answers that don't count

    @Test
    void anAddressThatGoogleHasNotConfirmedIsRefused() throws Exception {
        var start = start("");
        google.chosen(ANNA, EMAIL, false, start.query.get("nonce"), claims -> { });
        var response = callback(start, start.query.get("state"));
        assertThat(response.getRedirectedUrl()).isEqualTo(SITE + "/login?google=unconfirmed&returnTo=%2F");
        assertThat(accounts()).isZero();
    }

    @Test
    void cancellingLeadsBackToTheLogin() throws Exception {
        var start = start("?returnTo=/vocabulary");
        var response = mockMvc.perform(get("/api/auth/google/callback").param("error", "access_denied")
                .param("state", start.query.get("state")).cookie(start.cookie())).andReturn().getResponse();
        assertThat(response.getRedirectedUrl()).isEqualTo(SITE + "/login?google=cancelled&returnTo=%2Fvocabulary");
    }

    @Test
    void anAnswerThatThisBrowserDidNotAskForIsRefused() throws Exception {
        var attacker = start("");
        var victim = start("");
        google.chosen("google-attacker", "attacker@example.com", true, attacker.query.get("nonce"), claims -> { });
        assertRefused(callback(victim, attacker.query.get("state")));
        assertRefused(mockMvc.perform(get("/api/auth/google/callback").param("code", "code-1")
                .param("state", attacker.query.get("state"))).andReturn().getResponse());
        assertRefused(mockMvc.perform(get("/api/auth/google/callback").param("code", "code-1").param("state", "x")
                .cookie(new Cookie("google_login", "bnVsbA"))).andReturn().getResponse());
    }

    @Test
    void aForgedOrForeignIdTokenIsRefused() throws Exception {
        assertRefused(answerWith(claims -> claims.claim("nonce", "another")));
        assertRefused(answerWith(claims -> claims.audience("another-app")));
        assertRefused(answerWith(claims -> claims.issuer("https://evil.example")));
        assertRefused(answerWith(claims -> claims.expirationTime(new Date(0)).issueTime(new Date(0))));

        var start = start("");
        google.chosen(ANNA, EMAIL, true, start.query.get("nonce"), claims -> { });
        google.signsWithAForeignKey();
        assertRefused(callback(start, start.query.get("state")));
    }

    @Test
    void aProblemAtGoogleLeadsBackToTheLogin() throws Exception {
        var start = start("");
        google.isBroken();
        assertRefused(callback(start, start.query.get("state")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://evil.example", "//evil.example", "/\\evil.example", "javascript:alert(1)", "/api/auth/logout", "/a b"})
    void afterTheLoginNobodyLandsOnAForeignPage(String target) throws Exception {
        var start = started(mockMvc.perform(get("/api/auth/google").param("returnTo", target)).andReturn().getResponse());
        assertThat(comeBack(start, ANNA, EMAIL).getRedirectedUrl()).isEqualTo(SITE + "/");
    }

    // ---- helpers

    private record Start(MockHttpServletResponse response, Map<String, String> query) {
        Cookie cookie() {
            return new Cookie("google_login", response.getCookie("google_login").getValue());
        }
    }

    private Start start(String query) throws Exception {
        return started(mockMvc.perform(get("/api/auth/google" + query)).andReturn().getResponse());
    }

    private static Start started(MockHttpServletResponse response) {
        assertThat(response.getStatus()).isEqualTo(302);
        var query = new HashMap<String, String>();
        UriComponentsBuilder.fromUriString(response.getRedirectedUrl()).build().getQueryParams().toSingleValueMap()
                .forEach((name, value) -> query.put(name, UriUtils.decode(value, StandardCharsets.UTF_8)));
        return new Start(response, query);
    }

    private MockHttpServletResponse comeBack(Start start, String id, String email) throws Exception {
        google.chosen(id, email, true, start.query.get("nonce"), claims -> { });
        return callback(start, start.query.get("state"));
    }

    private MockHttpServletResponse answerWith(Consumer<JWTClaimsSet.Builder> change) throws Exception {
        var start = start("");
        google.chosen(ANNA, EMAIL, true, start.query.get("nonce"), change);
        return callback(start, start.query.get("state"));
    }

    private MockHttpServletResponse callback(Start start, String state) throws Exception {
        return mockMvc.perform(get("/api/auth/google/callback").param("code", "code-1").param("state", state).cookie(start.cookie()))
                .andReturn().getResponse();
    }

    private void assertRefused(MockHttpServletResponse response) {
        assertThat(response.getRedirectedUrl()).isEqualTo(SITE + "/login?google=failed&returnTo=%2F");
        assertNotSignedIn(response);
        assertThat(accounts()).isZero();
    }

    private static void assertNotSignedIn(MockHttpServletResponse response) {
        assertThat(Arrays.stream(response.getCookies()).map(Cookie::getName)).doesNotContain("access_token", "refresh_token");
    }

    private MockHttpServletResponse signUp() throws Exception {
        return mockMvc.perform(post("/api/auth/signup").header("Origin", SITE).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", EMAIL, "password", PASSWORD)))).andReturn().getResponse();
    }

    private MockHttpServletResponse connect(MockHttpServletResponse back, String password) throws Exception {
        return connect(new Cookie("google_proof", back.getCookie("google_proof").getValue()), password);
    }

    private MockHttpServletResponse connect(Cookie proof, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/google/link").header("Origin", SITE).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("password", password))).cookie(proof)).andReturn().getResponse();
    }

    private MockHttpServletResponse refresh(MockHttpServletResponse signedIn) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").header("Origin", SITE)
                .cookie(new Cookie("refresh_token", signedIn.getCookie("refresh_token").getValue()))).andReturn().getResponse();
    }

    private int accounts() {
        return jdbc.queryForObject("SELECT count(*) FROM identity.account", Integer.class);
    }
}
