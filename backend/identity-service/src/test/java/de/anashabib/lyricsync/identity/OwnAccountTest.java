package de.anashabib.lyricsync.identity;

import de.anashabib.lyricsync.identity.application.port.in.GoogleSignInUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleSignIn;
import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleUser;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Seeing and deleting one's own account, with a real Postgres and RabbitMQ. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OwnAccountTest {

    private static final String OURS = "http://localhost:5173";
    private static final String ACCOUNT = "/api/auth/account";
    private static final String EMAIL = "anna@example.com";
    private static final String PASSWORD = "lindenbaum42";
    private static final String RIGHT = "{\"password\": \"" + PASSWORD + "\"}";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired MovableClock clock;
    @Autowired RabbitTemplate rabbit;
    @Autowired GoogleSignInUseCase google;

    @BeforeEach
    void empty() {
        jdbc.update("DELETE FROM identity.account");
        jdbc.update("DELETE FROM identity.login_attempt");
        for (String queue : new String[]{"learning.account-created", "learning.account-deleted"}) {
            while (rabbit.receive(queue) != null) {
                // left over from an earlier test
            }
        }
    }

    @Test
    void theAccountShowsWhatWeStoreButNoPasswordAndNoToken() throws Exception {
        var anna = signUp(EMAIL);

        var response = data(anna);
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode body = json.readTree(response.getContentAsString());
        assertThat(body.propertyNames()).containsExactlyInAnyOrder("id", "email", "emailConfirmedAt", "role", "createdAt",
                "hasPassword", "googleId", "logins", "mails");
        assertThat(body.get("email").asString()).isEqualTo(EMAIL);
        assertThat(body.get("hasPassword").asBoolean()).isTrue();
        assertThat(body.get("logins").size()).isEqualTo(1);
        assertThat(response.getContentAsString()).doesNotContain("$2a$");
    }

    @Test
    void withoutAValidTokenThereIsNoDataAndTheLoginGoesOn() throws Exception {
        var anna = signUp(EMAIL);
        clock.pass(Duration.ofMinutes(16));

        var late = data(anna);
        assertThat(late.getStatus()).isEqualTo(401);
        assertThat(late.getHeaders("Set-Cookie")).as("the refresh token still works").isEmpty();
        assertThat(mockMvc.perform(get(ACCOUNT)).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mockMvc.perform(get(ACCOUNT).cookie(new Cookie("access_token", "not.a.token"))).andReturn().getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void deletingRemovesTheAccountAndTellsTheBackend() throws Exception {
        var anna = signUp(EMAIL);
        signUp("ben@example.com");
        UUID id = jdbc.queryForObject("SELECT id FROM identity.account WHERE email = ?", UUID.class, EMAIL);

        var response = remove(anna, RIGHT);

        assertThat(response.getStatus()).isEqualTo(204);
        assertThat(response.getHeaders("Set-Cookie")).hasSize(2).allMatch(cookie -> cookie.contains("Max-Age=0"));
        assertThat(jdbc.queryForList("SELECT email FROM identity.account", String.class)).containsExactly("ben@example.com");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM identity.login WHERE account_id = ?", Integer.class, id)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM identity.login_attempt", Integer.class)).isZero();
        assertThat(data(anna).getStatus()).as("a token that is still valid").isEqualTo(401);
        assertThat(remove(anna, RIGHT).getStatus()).isEqualTo(401);

        var message = rabbit.receive("learning.account-deleted", 10_000);
        assertThat(message).isNotNull();
        assertThat(json.readTree(message.getBody())).isEqualTo(json.readTree("{\"accountId\": \"" + id + "\"}"));
        assertThat(signUp(EMAIL).getStatus()).as("the address is free again").isEqualTo(201);
    }

    @Test
    void anOpenBrowserIsNotEnough() throws Exception {
        var anna = signUp(EMAIL);

        var response = remove(anna, "{}");
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(json.readTree(response.getContentAsString()).get("confirmWith")).isEqualTo(json.readTree("[\"PASSWORD\"]"));
        assertThat(remove(anna, null).getStatus()).isEqualTo(403);

        assertThat(remove(anna, "{\"password\": \"wrong-one12\"}").getStatus()).isEqualTo(422);
        remove(anna, "{\"password\": \"wrong-one12\"}");
        remove(anna, "{\"password\": \"wrong-one12\"}");
        assertThat(remove(anna, RIGHT).getStatus()).as("trying passwords is slowed down here too").isEqualTo(429);
        assertThat(accounts()).isEqualTo(1);
    }

    @Test
    void anAccountWithoutAPasswordNeedsAFreshGoogleLogin() throws Exception {
        String old = withGoogle();
        clock.pass(Duration.ofMinutes(11));

        var response = remove(old, null);
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(json.readTree(response.getContentAsString()).get("confirmWith")).isEqualTo(json.readTree("[\"GOOGLE\"]"));
        assertThat(accounts()).isEqualTo(1);

        assertThat(remove(withGoogle(), null).getStatus()).isEqualTo(204);
        assertThat(accounts()).isZero();
    }

    @Test
    void anotherWebsiteCannotDeleteAnything() throws Exception {
        var anna = signUp(EMAIL);

        assertThat(mockMvc.perform(delete(ACCOUNT).header("Origin", "https://evil.example").contentType(MediaType.APPLICATION_JSON)
                .content(RIGHT).cookie(anna.getCookie("refresh_token"))).andReturn().getResponse().getStatus()).isEqualTo(403);
        assertThat(accounts()).isEqualTo(1);
    }

    private MockHttpServletResponse signUp(String email) throws Exception {
        return mockMvc.perform(post("/api/auth/signup").header("Origin", OURS).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", PASSWORD)))).andReturn().getResponse();
    }

    private String withGoogle() {
        return ((GoogleSignIn.Done) google.signIn(new GoogleUser("google-anna", EMAIL, true), true)).signedIn().refreshToken();
    }

    private MockHttpServletResponse data(MockHttpServletResponse signedIn) throws Exception {
        return mockMvc.perform(get(ACCOUNT).cookie(new Cookie("access_token", signedIn.getCookie("access_token").getValue()))).andReturn().getResponse();
    }

    private MockHttpServletResponse remove(MockHttpServletResponse signedIn, String body) throws Exception {
        return remove(signedIn.getCookie("refresh_token").getValue(), body);
    }

    private MockHttpServletResponse remove(String token, String body) throws Exception {
        var request = delete(ACCOUNT).header("Origin", OURS).cookie(new Cookie("refresh_token", token));
        return mockMvc.perform(body == null ? request : request.contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse();
    }

    private int accounts() {
        return jdbc.queryForObject("SELECT count(*) FROM identity.account", Integer.class);
    }
}
