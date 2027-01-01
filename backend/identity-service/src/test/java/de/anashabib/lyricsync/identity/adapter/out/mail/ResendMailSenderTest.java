package de.anashabib.lyricsync.identity.adapter.out.mail;

import com.sun.net.httpserver.HttpServer;
import de.anashabib.lyricsync.identity.application.port.out.exception.MailRefusedException;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResendMailSenderTest {

    private static final EmailAddress ANNA = new EmailAddress("anna@example.com");

    private HttpServer resend;
    private volatile int status = 200;
    private volatile long delayMillis;
    private volatile String authorization;
    private volatile String userAgent;
    private volatile String body;

    @BeforeEach
    void start() throws IOException {
        resend = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        resend.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        resend.createContext("/emails", exchange -> {
            authorization = exchange.getRequestHeaders().getFirst("Authorization");
            userAgent = exchange.getRequestHeaders().getFirst("User-Agent");
            body = new String(exchange.getRequestBody().readAllBytes());
            try {
                Thread.sleep(delayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        resend.start();
    }

    @AfterEach
    void stop() {
        resend.stop(0);
    }

    @Test
    void sendsAShortMailWithOneLink() {
        sender(Duration.ofSeconds(5)).send(ANNA, MailPurpose.RESET_PASSWORD, "abc");

        JsonNode mail = JsonMapper.shared().readTree(body);
        assertThat(authorization).isEqualTo("Bearer key-for-this-test");
        assertThat(userAgent).isNotBlank();
        assertThat(mail.at("/from").asString()).isEqualTo("lyricsync <hello@example.com>");
        assertThat(mail.at("/to/0").asString()).isEqualTo("anna@example.com");
        assertThat(mail.at("/subject").asString()).isEqualTo("Set a new password");
        for (String part : new String[]{"/text", "/html"}) {
            assertThat(mail.at(part).asString()).containsOnlyOnce("https://lyricsync.example/reset-password#token=abc");
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 422})
    void aRefusedMailIsNotTriedAgain(int answer) {
        status = answer;
        assertThatThrownBy(() -> sender(Duration.ofSeconds(5)).send(ANNA, MailPurpose.CONFIRM_EMAIL, "abc"))
                .isInstanceOf(MailRefusedException.class).hasMessageNotContaining("anna");
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 403, 429, 500, 503})
    void everythingElseMayWorkLater(int answer) {
        status = answer;
        assertThatThrownBy(() -> sender(Duration.ofSeconds(5)).send(ANNA, MailPurpose.CONFIRM_EMAIL, "abc"))
                .isNotInstanceOf(MailRefusedException.class);
    }

    @Test
    void doesNotWaitForeverForAnAnswer() {
        delayMillis = 3_000;
        long start = System.nanoTime();
        assertThatThrownBy(() -> sender(Duration.ofMillis(300)).send(ANNA, MailPurpose.CONFIRM_EMAIL, "abc"))
                .isNotInstanceOf(MailRefusedException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofMillis(2_500));
    }

    @Test
    void withoutAKeyMailsGoToTheLogOnlyWhenThatIsAllowed() {
        MailConfig config = new MailConfig();
        assertThat(config.mailSender("http://localhost", "", "a", "b", true)).isInstanceOf(LogMailSender.class);
        assertThatThrownBy(() -> config.mailSender("http://localhost", " ", "a", "b", false)).hasMessageContaining("RESEND_API_KEY is missing");
        assertThat(config.mailSender("http://localhost", "key", "a", "b", true)).isInstanceOf(ResendMailSender.class);
    }

    private ResendMailSender sender(Duration limit) {
        String url = "http://localhost:" + resend.getAddress().getPort();
        return new ResendMailSender(MailConfig.client(url, "key-for-this-test", limit), "lyricsync <hello@example.com>", "https://lyricsync.example");
    }
}
