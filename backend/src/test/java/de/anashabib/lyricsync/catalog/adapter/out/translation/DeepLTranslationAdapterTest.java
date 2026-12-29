package de.anashabib.lyricsync.catalog.adapter.out.translation;

import de.anashabib.lyricsync.catalog.application.port.out.exception.TranslationException;
import de.anashabib.lyricsync.catalog.config.OutsideServicesConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static java.util.stream.Collectors.joining;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class DeepLTranslationAdapterTest {

    private static final String USAGE = "https://deepl.test/v2/usage";
    private static final String TRANSLATE = "https://deepl.test/v2/translate";

    private final RestClient.Builder http = RestClient.builder();
    private final MockRestServiceServer deepl = MockRestServiceServer.bindTo(http).build();
    private final CircuitBreaker breaker = DeepLConfig.breaker(OutsideServicesConfig.newRegistry());
    private final DeepLTranslationAdapter adapter = adapter("test-key:fx");

    @Test
    void sendsTheLinesWithTheWholeSongAsContext() {
        used(0, 500_000);
        deepl.expect(requestTo(TRANSLATE))
                .andExpect(header("Authorization", "DeepL-Auth-Key test-key:fx"))
                .andExpect(jsonPath("$.text", hasSize(2)))
                .andExpect(jsonPath("$.text[1]").value("Da steht ein Lindenbaum"))
                .andExpect(jsonPath("$.source_lang").value("DE"))
                .andExpect(jsonPath("$.target_lang").value("EN-US"))
                .andExpect(jsonPath("$.split_sentences").value("0"))
                .andExpect(jsonPath("$.context").value("the whole song"))
                .andRespond(translated(List.of("By the well", "There stands a linden tree")));

        assertThat(adapter.translate(List.of("Am Brunnen", "Da steht ein Lindenbaum"), "the whole song"))
                .containsExactly("By the well", "There stands a linden tree");
        deepl.verify();
    }

    @Test
    void sendsALongSongInPartsAndKeepsTheOrder() {
        List<String> lines = IntStream.range(0, 60).mapToObj(i -> "Zeile " + i).toList();
        List<String> english = IntStream.range(0, 60).mapToObj(i -> "Line " + i).toList();
        used(0, 500_000);
        deepl.expect(requestTo(TRANSLATE)).andExpect(jsonPath("$.text", hasSize(50)))
                .andRespond(translated(english.subList(0, 50)));
        deepl.expect(requestTo(TRANSLATE)).andExpect(jsonPath("$.text", hasSize(10)))
                .andRespond(translated(english.subList(50, 60)));

        assertThat(adapter.translate(lines, "")).isEqualTo(english);
    }

    @Test
    void sendsNothingThatWouldGoOverTheQuota() {
        used(499_996, 500_000); // 4 left; "Müde" has 4 characters, "Müde!" has 5
        assertThatThrownBy(() -> adapter.translate(List.of("Müde!"), ""))
                .isInstanceOf(TranslationException.class).hasMessageContaining("499996 of 500000");
        deepl.verify(); // /translate was never called

        deepl.reset();
        used(499_996, 500_000);
        deepl.expect(requestTo(TRANSLATE)).andRespond(translated(List.of("Tired")));
        assertThat(adapter.translate(List.of("Müde"), "context is free")).containsExactly("Tired");
    }

    @Test
    void keepsToOurOwnLimitWhenTheAccountAllowsMore() {
        used(499_999, 1_000_000_000_000L);

        assertThatThrownBy(() -> adapter.translate(List.of("Müde"), ""))
                .isInstanceOf(TranslationException.class).hasMessageContaining("of 500000");
    }

    @Test
    void triesAgainWhenDeepLIsBusy() {
        used(0, 500_000);
        deepl.expect(requestTo(TRANSLATE)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
        deepl.expect(requestTo(TRANSLATE)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        deepl.expect(requestTo(TRANSLATE)).andRespond(translated(List.of("Tired")));

        assertThat(adapter.translate(List.of("Müde"), "")).containsExactly("Tired");
    }

    @Test
    void givesUpAfterThreeTries() {
        used(0, 500_000);
        deepl.expect(times(3), requestTo(TRANSLATE)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> adapter.translate(List.of("Müde"), "")).isInstanceOf(TranslationException.class);
        deepl.verify();
    }

    @Test
    void doesNotRepeatWhatCantGetBetter() {
        used(0, 500_000);
        deepl.expect(times(1), requestTo(TRANSLATE)).andRespond(withStatus(HttpStatusCode.valueOf(456)));

        assertThatThrownBy(() -> adapter.translate(List.of("Müde"), ""))
                .isInstanceOf(TranslationException.class).hasMessageContaining("456");
        deepl.verify();
    }

    @Test
    void aBrokenConnectionIsATranslationProblemToo() {
        deepl.expect(requestTo(USAGE)).andRespond(withException(new IOException("no network")));

        assertThatThrownBy(() -> adapter.translate(List.of("Müde"), "")).isInstanceOf(TranslationException.class);
    }

    @Test
    void refusesAnAnswerWithMissingLines() {
        used(0, 500_000);
        deepl.expect(requestTo(TRANSLATE)).andRespond(translated(List.of("Only one")));

        assertThatThrownBy(() -> adapter.translate(List.of("Eins", "Zwei"), ""))
                .isInstanceOf(TranslationException.class).hasMessageContaining("1 translations for 2 lines");
    }

    @Test
    void asksNobodyWhileTheBreakerIsOpenAndTriesAgainLater() {
        deepl.expect(times(5), requestTo(USAGE)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        for (int song = 0; song < 3; song++) { // 3 tries, 2 tries until it opens, none
            assertThatThrownBy(() -> adapter.translate(List.of("Müde"), "")).isInstanceOf(TranslationException.class);
        }
        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        deepl.verify();

        deepl.reset();
        breaker.transitionToHalfOpenState(); // what the breaker does by itself after a minute
        used(0, 500_000);
        deepl.expect(requestTo(TRANSLATE)).andRespond(translated(List.of("Tired")));
        assertThat(adapter.translate(List.of("Müde"), "")).containsExactly("Tired");
        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @ParameterizedTest
    @ValueSource(ints = {403, 456}) // a refused key, used-up characters
    void aProblemWithOurAccountIsNoOutage(int status) {
        deepl.expect(times(10), requestTo(USAGE)).andRespond(withStatus(HttpStatusCode.valueOf(status)));
        for (int song = 0; song < 10; song++) {
            assertThatThrownBy(() -> adapter.translate(List.of("Müde"), "")).hasMessageContaining("" + status);
        }
        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
        deepl.verify();
    }

    @Test
    void doesNotWaitLongForAServerThatNeverAnswers() throws IOException {
        try (ServerSocket silent = new ServerSocket(0, 5, InetAddress.getLoopbackAddress())) {
            var hanging = new DeepLTranslationAdapter(
                    DeepLConfig.client("http://localhost:" + silent.getLocalPort(), Duration.ofMillis(300)),
                    "test-key:fx", 500_000, breaker, Duration.ofMinutes(1), Duration.ZERO);

            assertTimeoutPreemptively(Duration.ofSeconds(4), () ->
                    assertThatThrownBy(() -> hanging.translate(List.of("Müde"), ""))
                            .isInstanceOf(TranslationException.class).hasMessageContaining("can't be reached"));
        }
    }

    @Test
    void stopsWhenOneSongTakesTooLong() {
        var impatient = new DeepLTranslationAdapter(http.build(), "test-key:fx", 500_000, breaker,
                Duration.ZERO, Duration.ZERO);

        assertThatThrownBy(() -> impatient.translate(List.of("Müde"), ""))
                .isInstanceOf(TranslationException.class).hasMessageContaining("took longer");
        deepl.verify(); // nothing was sent any more
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void warnsWhenFourFifthsOfOurCharactersAreUsed(CapturedOutput log) {
        used(399_995, 1_000_000);
        deepl.expect(requestTo(TRANSLATE)).andRespond(translated(List.of("Tired")));
        adapter.translate(List.of("Müde"), "");
        assertThat(log).doesNotContain("characters are used");

        deepl.reset();
        used(399_996, 1_000_000);
        deepl.expect(requestTo(TRANSLATE)).andRespond(translated(List.of("Tired")));
        adapter.translate(List.of("Müde"), "");
        assertThat(log).contains("400000 of our 500000 characters are used");
    }

    @Test
    void callsNobodyWithoutAKey() {
        assertThatThrownBy(() -> adapter(" ").translate(Collections.nCopies(1, "Müde"), ""))
                .isInstanceOf(TranslationException.class).hasMessageContaining("DEEPL_API_KEY");
        deepl.verify();
    }

    private DeepLTranslationAdapter adapter(String key) {
        return new DeepLTranslationAdapter(http.baseUrl("https://deepl.test").build(), key, 500_000, breaker,
                Duration.ofMinutes(1), Duration.ZERO);
    }

    private void used(long count, long limit) {
        deepl.expect(requestTo(USAGE)).andExpect(header("Authorization", "DeepL-Auth-Key test-key:fx"))
                .andRespond(withSuccess("{\"character_count\": %d, \"character_limit\": %d}".formatted(count, limit),
                        MediaType.APPLICATION_JSON));
    }

    private static org.springframework.test.web.client.ResponseCreator translated(List<String> texts) {
        return withSuccess(texts.stream()
                .map(text -> "{\"detected_source_language\": \"DE\", \"text\": \"" + text + "\"}")
                .collect(joining(",", "{\"translations\": [", "]}")), MediaType.APPLICATION_JSON);
    }
}
