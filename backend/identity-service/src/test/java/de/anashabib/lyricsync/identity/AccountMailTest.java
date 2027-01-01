package de.anashabib.lyricsync.identity;

import de.anashabib.lyricsync.identity.FakeMails.Mail;
import de.anashabib.lyricsync.identity.application.port.in.SendMailUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.MailRequested;
import de.anashabib.lyricsync.identity.application.port.out.exception.MailRefusedException;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Confirming the address, "Forgot password" and changing the password. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AccountMailTest {

    private static final String FIRST = "lindenbaum42";
    private static final String SECOND = "brunnentor77";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired MovableClock clock;
    @Autowired FakeMails mails;
    @Autowired SendMailUseCase sendMail;
    @Autowired IncompleteEventPublications waiting;

    /** A new address for each test, because mails are sent in the background. */
    private final String email = "learner-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";

    @BeforeEach
    @AfterEach
    void mailsWork() {
        mails.failure = null;
        jdbc.update("DELETE FROM identity.login_attempt");
    }

    // ---- confirming the address

    @Test
    void theLinkInTheFirstMailConfirmsTheAddressOnce() throws Exception {
        String login = refreshToken(signUp());
        Mail mail = next(MailPurpose.CONFIRM_EMAIL);

        assertThat(verified(login)).isFalse();
        assertThat(send("/verify-email", null, "token", mail.secret()).getStatus()).isEqualTo(204);
        assertThat(jdbc.queryForObject("SELECT email_verified_at IS NOT NULL FROM identity.account WHERE email = ?", Boolean.class, email)).isTrue();

        var again = send("/verify-email", null, "token", mail.secret());
        assertThat(again.getStatus()).isEqualTo(410);
        assertThat(detail(again)).isEqualTo("This link was already used.");
    }

    @Test
    void aWrongOrOldLinkSaysWhatToDo() throws Exception {
        signUp();
        String secret = next(MailPurpose.CONFIRM_EMAIL).secret();
        assertThat(send("/verify-email", null, "token", "nonsense").getStatus()).isEqualTo(410);

        clock.pass(Duration.ofDays(3).plusSeconds(1));
        var late = send("/verify-email", null, "token", secret);
        assertThat(late.getStatus()).isEqualTo(410);
        assertThat(detail(late)).isEqualTo("This link is too old. Ask for a new one.");
    }

    @Test
    void theMailCanBeSentAgainUntilTheAddressIsConfirmed() throws Exception {
        String login = refreshToken(signUp());
        next(MailPurpose.CONFIRM_EMAIL);

        assertThat(send("/verify-email/again", login).getStatus()).isEqualTo(202);
        assertThat(send("/verify-email", null, "token", next(MailPurpose.CONFIRM_EMAIL).secret()).getStatus()).isEqualTo(204);
        assertThat(send("/verify-email/again", login).getStatus()).isEqualTo(202);
        assertThat(mails.next(email, 1)).isNull();
        assertThat(send("/verify-email/again", null).getStatus()).isEqualTo(401);
    }

    // ---- forgot password

    @Test
    void aNewPasswordSignsOutEveryDeviceAndSignsInHere() throws Exception {
        String phone = refreshToken(signUp());
        next(MailPurpose.CONFIRM_EMAIL);
        assertThat(send("/password/forgot", null, "email", email.toUpperCase()).getStatus()).isEqualTo(202);
        String secret = next(MailPurpose.RESET_PASSWORD).secret();

        var reset = send("/password/reset", null, "token", secret, "password", SECOND);
        assertThat(reset.getStatus()).isEqualTo(200);
        assertThat(json.readTree(reset.getContentAsString()).at("/emailVerified").asBoolean()).as("the mail proves the address").isTrue();
        assertThat(send("/refresh", phone).getStatus()).isEqualTo(401);
        assertThat(send("/refresh", refreshToken(reset)).getStatus()).isEqualTo(200);
        assertThat(logIn(FIRST)).isEqualTo(401);
        assertThat(logIn(SECOND)).isEqualTo(200);
        assertThat(send("/password/reset", null, "token", secret, "password", FIRST).getStatus()).as("works once").isEqualTo(410);
    }

    @Test
    void aRefusedPasswordDoesNotUseUpTheLink() throws Exception {
        String secret = forgotten();
        var refused = send("/password/reset", null, "token", secret, "password", "linde1");
        assertThat(refused.getStatus()).isEqualTo(422);
        assertThat(json.readTree(refused.getContentAsString()).at("/errors/0/message").asString()).isEqualTo("Add 1 more letter.");
        assertThat(send("/password/reset", null, "token", secret, "password", SECOND).getStatus()).isEqualTo(200);
    }

    @Test
    void theLinkWorksForAnHourAndOnlyForItsOwnPurpose() throws Exception {
        String secret = forgotten();
        assertThat(send("/verify-email", null, "token", secret).getStatus()).isEqualTo(410);
        clock.pass(Duration.ofMinutes(61));
        assertThat(send("/password/reset", null, "token", secret, "password", SECOND).getStatus()).isEqualTo(410);
    }

    @Test
    void twoClicksAtTheSameMomentUseTheLinkOnce() throws Exception {
        String secret = forgotten();
        var one = CompletableFuture.supplyAsync(() -> reset(secret));
        var two = CompletableFuture.supplyAsync(() -> reset(secret));
        assertThat(new int[]{one.get(), two.get()}).containsExactlyInAnyOrder(200, 410);
    }

    @Test
    void theAnswerDoesNotTellWhetherThereIsAnAccount() throws Exception {
        var unknown = send("/password/forgot", null, "email", email);
        signUp();
        var known = send("/password/forgot", null, "email", email);

        assertThat(unknown.getStatus()).isEqualTo(202).isEqualTo(known.getStatus());
        assertThat(unknown.getContentAsString()).isEqualTo(known.getContentAsString()).isEmpty();
        assertThat(unknown.getHeaderNames()).isEqualTo(known.getHeaderNames());
        assertThat(send("/password/forgot", null, "email", "nonsense").getStatus()).isEqualTo(422);
    }

    @Test
    void waitingAfterWrongPasswordsEndsWithTheNewPassword() throws Exception {
        String secret = forgotten();
        for (int i = 0; i < 3; i++) {
            logIn("wrong");
        }
        assertThat(logIn(FIRST)).isEqualTo(429);
        assertThat(reset(secret)).isEqualTo(200);
        assertThat(logIn(SECOND)).isEqualTo(200);
    }

    @Test
    void anAccountWithoutAPasswordCanSetOne() throws Exception {
        String login = refreshToken(signUp());
        next(MailPurpose.CONFIRM_EMAIL);
        jdbc.update("UPDATE identity.account SET password_hash = NULL WHERE email = ?", email); // as Google accounts will be
        var change = send("/password/change", login, "currentPassword", "", "newPassword", SECOND);
        assertThat(change.getStatus()).isEqualTo(422);
        send("/password/forgot", null, "email", email);
        assertThat(reset(next(MailPurpose.RESET_PASSWORD).secret())).isEqualTo(200);
        assertThat(logIn(SECOND)).isEqualTo(200);
    }

    // ---- limits and failures

    @Test
    void anAddressGetsAtMostThreeMailsAnHour() throws Exception {
        signUp();
        for (int i = 0; i < 4; i++) {
            assertThat(send("/password/forgot", null, "email", email).getStatus()).isEqualTo(202);
        }
        for (int i = 0; i < 3; i++) {
            assertThat(mails.next(email, 5)).as("mail " + i).isNotNull();
        }
        assertThat(mails.next(email, 1)).isNull();

        clock.pass(Duration.ofMinutes(61));
        send("/password/forgot", null, "email", email);
        assertThat(mails.next(email, 5)).isNotNull();
    }

    @Test
    void aMailThatCouldNotBeSentIsSentLater() throws Exception {
        mails.failure = new IllegalStateException("the mail service is down");
        signUp();
        assertThat(mails.next(email, 1)).isNull();
        assertThat(outbox()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT string_agg(serialized_event, '') FROM identity.event_publication", String.class))
                .as("no usable link in the database").doesNotContain("token", "secret");

        mails.failure = null;
        waiting.resubmitIncompletePublications(event -> event.getEvent() instanceof MailRequested request && request.email().equals(email));
        assertThat(send("/verify-email", null, "token", next(MailPurpose.CONFIRM_EMAIL).secret()).getStatus()).isEqualTo(204);
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM identity.email_token t JOIN identity.account a ON a.id = t.account_id WHERE a.email = ?""", Integer.class, email))
                .as("trying again doesn't count as another mail").isEqualTo(1);
    }

    @Test
    void aRefusedMailIsForgottenAndAVeryLateOneToo() throws Exception {
        mails.failure = new MailRefusedException("Resend answered 422");
        signUp();
        for (int i = 0; i < 50 && outbox() > 0; i++) {
            Thread.sleep(100);
        }
        assertThat(outbox()).isZero();

        mails.failure = null;
        sendMail.send(MailRequested.now(email, MailPurpose.RESET_PASSWORD, clock.instant().minus(Duration.ofMinutes(61))));
        assertThat(mails.next(email, 1)).isNull();

        mails.failure = new IllegalStateException("down");
        var fresh = MailRequested.now(email, MailPurpose.RESET_PASSWORD, clock.instant());
        assertThatThrownBy(() -> sendMail.send(fresh)).as("the outbox has to notice").hasMessage("down");
    }

    // ---- changing the password while signed in

    @Test
    void changingThePasswordKeepsThisLoginAndEndsTheOthers() throws Exception {
        String here = refreshToken(signUp());
        next(MailPurpose.CONFIRM_EMAIL);
        String phone = refreshToken(send("/login", null, "email", email, "password", FIRST));
        send("/password/forgot", null, "email", email);
        String oldLink = next(MailPurpose.RESET_PASSWORD).secret();

        assertThat(send("/password/change", here, "currentPassword", FIRST, "newPassword", SECOND).getStatus()).isEqualTo(204);
        assertThat(send("/refresh", here).getStatus()).isEqualTo(200);
        assertThat(send("/refresh", phone).getStatus()).isEqualTo(401);
        assertThat(logIn(SECOND)).isEqualTo(200);
        assertThat(reset(oldLink)).as("an older link can't undo it").isEqualTo(410);
    }

    @Test
    void theOldPasswordIsNeededAndCannotBeGuessedHere() throws Exception {
        String login = refreshToken(signUp());
        var wrong = send("/password/change", login, "currentPassword", "wrong", "newPassword", SECOND);
        assertThat(wrong.getStatus()).isEqualTo(422);
        assertThat(json.readTree(wrong.getContentAsString()).at("/errors/0/field").asString()).isEqualTo("currentPassword");
        for (int i = 0; i < 2; i++) {
            send("/password/change", login, "currentPassword", "wrong", "newPassword", SECOND);
        }
        assertThat(send("/password/change", login, "currentPassword", FIRST, "newPassword", SECOND).getStatus()).isEqualTo(429);
        assertThat(send("/password/change", null, "currentPassword", FIRST, "newPassword", SECOND).getStatus()).isEqualTo(401);
    }

    @Test
    void aWeakNewPasswordIsRefusedAtItsOwnField() throws Exception {
        String login = refreshToken(signUp());
        var weak = send("/password/change", login, "currentPassword", FIRST, "newPassword", "abc");
        assertThat(weak.getStatus()).isEqualTo(422);
        assertThat(json.readTree(weak.getContentAsString()).at("/errors/0/field").asString()).isEqualTo("newPassword");
    }

    // ---- helpers

    private MockHttpServletResponse signUp() throws Exception {
        var response = send("/signup", null, "email", email, "password", FIRST);
        assertThat(response.getStatus()).isEqualTo(201);
        return response;
    }

    private String forgotten() throws Exception {
        signUp();
        next(MailPurpose.CONFIRM_EMAIL);
        send("/password/forgot", null, "email", email);
        return next(MailPurpose.RESET_PASSWORD).secret();
    }

    private int reset(String secret) {
        try {
            return send("/password/reset", null, "token", secret, "password", SECOND).getStatus();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private int logIn(String password) throws Exception {
        return send("/login", null, "email", email, "password", password).getStatus();
    }

    private boolean verified(String login) throws Exception {
        return json.readTree(send("/refresh", login).getContentAsString()).at("/emailVerified").asBoolean();
    }

    private Mail next(MailPurpose purpose) throws Exception {
        Mail mail = mails.next(email, 10);
        assertThat(mail).isNotNull();
        assertThat(mail.purpose()).isEqualTo(purpose);
        return mail;
    }

    private int outbox() {
        return jdbc.queryForObject("SELECT count(*) FROM identity.event_publication WHERE serialized_event LIKE ?", Integer.class, "%" + email + "%");
    }

    private String detail(MockHttpServletResponse response) throws Exception {
        return json.readTree(response.getContentAsString()).at("/detail").asString();
    }

    private static String refreshToken(MockHttpServletResponse response) {
        return response.getCookie("refresh_token").getValue();
    }

    private MockHttpServletResponse send(String path, String login, String... fields) throws Exception {
        Map<String, String> body = new HashMap<>();
        for (int i = 0; i < fields.length; i += 2) {
            body.put(fields[i], fields[i + 1]);
        }
        var request = post("/api/auth" + path).header("Origin", "http://localhost:5173")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mockMvc.perform(login == null ? request : request.cookie(new Cookie("refresh_token", login))).andReturn().getResponse();
    }
}
