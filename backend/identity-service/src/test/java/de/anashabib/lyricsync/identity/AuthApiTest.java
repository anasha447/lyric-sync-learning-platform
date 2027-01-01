package de.anashabib.lyricsync.identity;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import de.anashabib.lyricsync.identity.application.port.in.ChangeRoleUseCase;
import de.anashabib.lyricsync.identity.application.port.out.LoginAttemptStore;
import de.anashabib.lyricsync.identity.application.port.out.LoginStore;
import de.anashabib.lyricsync.identity.domain.model.enums.Role;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthApiTest {

    private static final String OURS = "http://localhost:5173";
    private static final String EMAIL = "anna@example.com";
    private static final String PASSWORD = "lindenbaum42";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired MovableClock clock;
    @Autowired RabbitTemplate rabbit;
    @Autowired ChangeRoleUseCase changeRole;
    @Autowired LoginStore logins;
    @Autowired LoginAttemptStore attempts;

    @BeforeEach
    void empty() {
        jdbc.update("DELETE FROM identity.account");
        jdbc.update("DELETE FROM identity.login_attempt");
        while (rabbit.receive("learning.account-created") != null) {
            // left over from an earlier test
        }
    }

    // ---- signing up

    @Test
    void signingUpCreatesAnAccountAndSignsIn() throws Exception {
        var response = signUp(" Anna@Example.com", PASSWORD);

        assertThat(response.getStatus()).isEqualTo(201);
        assertThat(body(response)).isEqualTo(json.readTree("""
                {"email": "anna@example.com", "emailVerified": false, "role": "MEMBER"}"""));
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(refresh(token(response)).getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT password_hash FROM identity.account", String.class)).startsWith("$2a$12$");
    }

    @Test
    void theCookiesCannotBeReadByScriptsOrSentAnywhereElse() throws Exception {
        assertThat(signUp(EMAIL, PASSWORD).getHeaders("Set-Cookie")).satisfiesExactly(
                access -> assertThat(access).startsWith("access_token=").contains("Path=/api;", "Max-Age=900;", "Secure", "HttpOnly", "SameSite=Lax"),
                refresh -> assertThat(refresh).startsWith("refresh_token=").contains("Path=/api/auth;", "Max-Age=2160000;", "Secure", "HttpOnly", "SameSite=Lax"));
    }

    @Test
    void withoutKeepMeSignedInTheBrowserForgetsTheLogin() throws Exception {
        var response = send(post("/api/auth/signup"), Map.of("email", EMAIL, "password", PASSWORD, "keepSignedIn", false));
        assertThat(response.getHeaders("Set-Cookie")).hasSize(2).noneMatch(cookie -> cookie.contains("Max-Age") || cookie.contains("Expires"));

        clock.pass(Duration.ofHours(25));
        assertThat(refresh(token(response)).getStatus()).isEqualTo(401);
    }

    @Test
    void everyProblemOfTheFormIsNamedAtOnce() throws Exception {
        var response = signUp("anna@", "abc");

        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(body(response).at("/errors")).isEqualTo(json.readTree("""
                [{"field": "email", "message": "This doesn't look like an email address."},
                 {"field": "password", "message": "Add 3 more letters."},
                 {"field": "password", "message": "Add 2 more numbers."}]"""));
        assertThat(accounts()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"password12", "Passwort2026", "ichbinanna12", "lyricsync99"})
    void easyPasswordsAreRefusedWithTheRealList(String password) throws Exception {
        assertThat(signUp(EMAIL, password).getStatus()).isEqualTo(422);
    }

    @Test
    void aPasswordAbove72BytesGetsAClearAnswer() throws Exception {
        var response = signUp(EMAIL, "lindenbaum42" + "ü".repeat(40));
        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(body(response).at("/errors/0/message").asString()).contains("too long");
        assertThat(logIn(EMAIL, "lindenbaum42" + "ü".repeat(40)).getStatus()).isEqualTo(401);
    }

    @Test
    void missingFieldsAreABadRequest() throws Exception {
        var response = send(post("/api/auth/signup"), Map.of("email", EMAIL));
        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(body(response).at("/errors/0/field").asString()).isEqualTo("password");
    }

    @Test
    void oneEmailAddressIsOneAccount() throws Exception {
        signUp(EMAIL, PASSWORD);
        var second = signUp("ANNA@example.com", "brunnentor77");

        assertThat(second.getStatus()).isEqualTo(409);
        assertThat(body(second).at("/detail").asString()).isEqualTo("This email already has an account. Log in instead.");
        assertThat(second.getHeaders("Set-Cookie")).isEmpty();
    }

    @Test
    void twoSignUpsAtTheSameMomentMakeOneAccount() throws Exception {
        assertThat(atOnce(4, () -> signUp(EMAIL, PASSWORD).getStatus())).containsExactlyInAnyOrder(201, 409, 409, 409);
        assertThat(accounts()).isEqualTo(1);
    }

    @Test
    void theBackendIsToldAboutTheNewAccount() throws Exception {
        signUp(EMAIL, PASSWORD);

        var message = rabbit.receive("learning.account-created", 10_000);
        assertThat(message).isNotNull();
        UUID id = jdbc.queryForObject("SELECT id FROM identity.account", UUID.class);
        assertThat(json.readTree(message.getBody())).isEqualTo(json.readTree("""
                {"accountId": "%s", "emailVerified": false}""".formatted(id)));
    }

    // ---- logging in

    @Test
    void loggingInWorksWithAnySpellingOfTheAddress() throws Exception {
        signUp(EMAIL, PASSWORD);
        assertThat(logIn("Anna@EXAMPLE.com ", PASSWORD).getStatus()).isEqualTo(200);
    }

    @Test
    void aWrongPasswordAndAnUnknownAddressGetTheSameAnswer() throws Exception {
        signUp(EMAIL, PASSWORD);
        var wrong = logIn(EMAIL, "brunnentor77");
        var unknown = logIn("nobody@example.com", "brunnentor77");
        var nonsense = logIn("nobody", "brunnentor77");

        assertThat(List.of(wrong.getStatus(), unknown.getStatus(), nonsense.getStatus())).containsOnly(401);
        assertThat(wrong.getContentAsString()).isEqualTo(unknown.getContentAsString()).isEqualTo(nonsense.getContentAsString());
    }

    @ParameterizedTest
    @ValueSource(strings = {EMAIL, "nobody@example.com"})
    void wrongPasswordsSlowDownTheNextTryAlsoWithoutAnAccount(String email) throws Exception {
        signUp(EMAIL, PASSWORD);
        for (int i = 0; i < 3; i++) {
            assertThat(logIn(email, "brunnentor77").getStatus()).isEqualTo(401);
        }
        var tooEarly = logIn(email, "brunnentor77");
        assertThat(tooEarly.getStatus()).isEqualTo(429);
        assertThat(tooEarly.getHeader("Retry-After")).isEqualTo("5");
        assertThat(body(tooEarly).at("/detail").asString()).isEqualTo("Too many tries. Wait 5 seconds and try again.");
    }

    @Test
    void theAccountIsNeverLocked() throws Exception {
        signUp(EMAIL, PASSWORD);
        for (int i = 0; i < 12; i++) {
            logIn(EMAIL, "brunnentor77");
            clock.pass(Duration.ofMinutes(1));
        }
        assertThat(logIn(EMAIL, PASSWORD).getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM identity.login_attempt", Integer.class)).as("counting starts again").isZero();
    }

    @Test
    void manyTriesAtTheSameMomentDoNotSlipThrough() throws Exception {
        signUp(EMAIL, PASSWORD);
        assertThat(atOnce(12, () -> logIn(EMAIL, "brunnentor77").getStatus()))
                .filteredOn(status -> status == 401).hasSize(3);
    }

    // ---- staying signed in

    @Test
    void theAccessTokenCanBeCheckedWithThePublicKeys() throws Exception {
        String token = signUp(EMAIL, PASSWORD).getCookie("access_token").getValue();
        JWTClaimsSet claims = check(token);

        assertThat(claims.getSubject()).isEqualTo(jdbc.queryForObject("SELECT id::text FROM identity.account", String.class));
        assertThat(claims.getIssuer()).isEqualTo("lyricsync-identity");
        assertThat(claims.getAudience()).containsExactly("lyricsync");
        assertThat(claims.getStringClaim("role")).isEqualTo("MEMBER");
        assertThat(Duration.between(claims.getIssueTime().toInstant(), claims.getExpirationTime().toInstant())).isEqualTo(Duration.ofMinutes(15));
        assertThat(claims.toString()).doesNotContain(EMAIL);
    }

    @Test
    void thePrivateKeyStaysPrivate() throws Exception {
        var response = mockMvc.perform(get("/.well-known/jwks.json")).andReturn().getResponse();
        assertThat(body(response).at("/keys/0").propertyNames()).containsExactlyInAnyOrder("kty", "e", "use", "kid", "alg", "n");
    }

    @Test
    void everyVisitStartsNew25Days() throws Exception {
        String token = token(signUp(EMAIL, PASSWORD));
        for (int i = 0; i < 4; i++) {
            clock.pass(Duration.ofDays(24));
            var response = refresh(token);
            assertThat(response.getStatus()).as("visit " + i).isEqualTo(200);
            token = token(response);
        }
        clock.pass(Duration.ofDays(25).plusSeconds(1));
        assertThat(refresh(token).getStatus()).isEqualTo(401);
    }

    @Test
    void twoTabsCanRenewAtTheSameMoment() throws Exception {
        String token = token(signUp(EMAIL, PASSWORD));
        List<MockHttpServletResponse> tabs = atOnce(2, () -> refresh(token));

        assertThat(tabs).allMatch(tab -> tab.getStatus() == 200);
        clock.pass(Duration.ofMinutes(20));
        for (var tab : tabs) {
            assertThat(refresh(token(tab)).getStatus()).isEqualTo(200);
        }
    }

    @Test
    void aStolenTokenEndsTheLoginForBoth() throws Exception {
        String stolen = token(signUp(EMAIL, PASSWORD));
        String otherDevice = token(logIn(EMAIL, PASSWORD));
        String current = token(refresh(stolen));

        clock.pass(Duration.ofSeconds(29));
        assertThat(refresh(stolen).getStatus()).as("the second tab").isEqualTo(200);
        clock.pass(Duration.ofSeconds(2));
        var late = refresh(stolen);
        assertThat(late.getStatus()).isEqualTo(401);
        assertThat(late.getHeaders("Set-Cookie")).hasSize(2).allMatch(cookie -> cookie.contains("Max-Age=0"));
        assertThat(refresh(current).getStatus()).isEqualTo(401);
        assertThat(refresh(otherDevice).getStatus()).as("another login isn't touched").isEqualTo(200);
    }

    @Test
    void theDatabaseHoldsNoUsableToken() throws Exception {
        String token = token(signUp(EMAIL, PASSWORD));
        assertThat(jdbc.queryForObject("SELECT encode(token_hash, 'escape') FROM identity.refresh_token", String.class)).doesNotContain(token);
    }

    // ---- signing out

    @Test
    void signingOutEndsOnlyThisLogin() throws Exception {
        String here = token(signUp(EMAIL, PASSWORD));
        String phone = token(logIn(EMAIL, PASSWORD));

        var response = withToken("/api/auth/logout", here);
        assertThat(response.getStatus()).isEqualTo(204);
        assertThat(response.getHeaders("Set-Cookie")).hasSize(2).allMatch(cookie -> cookie.contains("Max-Age=0"));
        assertThat(refresh(here).getStatus()).isEqualTo(401);
        assertThat(refresh(phone).getStatus()).isEqualTo(200);
        assertThat(withToken("/api/auth/logout", here).getStatus()).as("twice is fine").isEqualTo(204);
    }

    @Test
    void signingOutEverywhereEndsAllLoginsOfThisAccountOnly() throws Exception {
        String here = token(signUp(EMAIL, PASSWORD));
        String phone = token(logIn(EMAIL, PASSWORD));
        String somebodyElse = token(signUp("ben@example.com", PASSWORD));

        assertThat(withToken("/api/auth/logout-all", here).getStatus()).isEqualTo(204);
        assertThat(refresh(here).getStatus()).isEqualTo(401);
        assertThat(refresh(phone).getStatus()).isEqualTo(401);
        assertThat(refresh(somebodyElse).getStatus()).isEqualTo(200);
        assertThat(withToken("/api/auth/logout-all", here).getStatus()).isEqualTo(401);
    }

    // ---- everything else

    @ParameterizedTest
    @ValueSource(strings = {"/signup", "/login", "/refresh", "/logout", "/logout-all",
            "/verify-email", "/verify-email/again", "/password/forgot", "/password/reset", "/password/change"})
    void otherWebsitesCannotActInALearnersName(String path) throws Exception {
        for (String origin : new String[]{"https://evil.example", "null", OURS + ".evil.example", null}) {
            MockHttpServletRequestBuilder request = post("/api/auth" + path).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\": \"anna@example.com\", \"password\": \"lindenbaum42\"}");
            var response = mockMvc.perform(origin == null ? request : request.header("Origin", origin)).andReturn().getResponse();
            assertThat(response.getStatus()).as(path + " from " + origin).isEqualTo(403);
            assertThat(response.getContentType()).startsWith("application/problem+json");
        }
        assertThat(accounts()).isZero();
    }

    @Test
    void anAdminIsMadeByTheCommandAndSeesItAtTheNextRenewal() throws Exception {
        String token = token(signUp(EMAIL, PASSWORD));
        changeRole.changeRole("Anna@example.com", Role.ADMIN);

        var renewed = refresh(token);
        assertThat(body(renewed).at("/role").asString()).isEqualTo("ADMIN");
        assertThat(check(renewed.getCookie("access_token").getValue()).getStringClaim("role")).isEqualTo("ADMIN");
        assertThatThrownBy(() -> changeRole.changeRole("nobody@example.com", Role.ADMIN)).hasMessageContaining("No account");
    }

    @Test
    void aRoleInTheRequestIsIgnored() throws Exception {
        var response = send(post("/api/auth/signup"), Map.of("email", EMAIL, "password", PASSWORD, "role", "ADMIN"));
        assertThat(jdbc.queryForList("SELECT role FROM identity.account WHERE role <> 'MEMBER'")).as("status " + response.getStatus()).isEmpty();
    }

    @Test
    void oldLoginsAndTriesAreDeleted() throws Exception {
        signUp(EMAIL, PASSWORD);
        logIn("nobody@example.com", PASSWORD);
        logins.deleteOld(clock.instant());
        attempts.deleteOld(clock.instant());
        assertThat(rows("login")).isEqualTo(1);
        assertThat(rows("login_attempt")).isEqualTo(1);

        clock.pass(Duration.ofDays(26));
        logins.deleteOld(clock.instant());
        attempts.deleteOld(clock.instant());
        assertThat(rows("login") + rows("refresh_token") + rows("login_attempt")).isZero();
        assertThat(accounts()).isEqualTo(1);
    }

    // ---- helpers

    private MockHttpServletResponse signUp(String email, String password) throws Exception {
        return send(post("/api/auth/signup"), Map.of("email", email, "password", password));
    }

    private MockHttpServletResponse logIn(String email, String password) throws Exception {
        return send(post("/api/auth/login"), Map.of("email", email, "password", password));
    }

    private MockHttpServletResponse refresh(String token) throws Exception {
        return withToken("/api/auth/refresh", token);
    }

    private MockHttpServletResponse withToken(String path, String token) throws Exception {
        return mockMvc.perform(post(path).header("Origin", OURS).cookie(new Cookie("refresh_token", token))).andReturn().getResponse();
    }

    private MockHttpServletResponse send(MockHttpServletRequestBuilder request, Map<String, Object> body) throws Exception {
        return mockMvc.perform(request.header("Origin", OURS).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body))).andReturn().getResponse();
    }

    private static String token(MockHttpServletResponse response) {
        return response.getCookie("refresh_token").getValue();
    }

    private JsonNode body(MockHttpServletResponse response) throws Exception {
        return json.readTree(response.getContentAsString());
    }

    private JWTClaimsSet check(String token) throws Exception {
        String keys = mockMvc.perform(get("/.well-known/jwks.json")).andReturn().getResponse().getContentAsString();
        var processor = new DefaultJWTProcessor<>();
        processor.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.RS256, new ImmutableJWKSet<>(JWKSet.parse(keys))));
        return processor.process(token, null);
    }

    private int accounts() {
        return rows("account");
    }

    private int rows(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM identity." + table, Integer.class);
    }

    private static <T> List<T> atOnce(int times, Callable<T> call) throws Exception {
        try (ExecutorService threads = Executors.newFixedThreadPool(times)) {
            List<T> results = new ArrayList<>();
            for (Future<T> result : threads.invokeAll(Collections.nCopies(times, call))) {
                results.add(result.get());
            }
            return results;
        }
    }
}
