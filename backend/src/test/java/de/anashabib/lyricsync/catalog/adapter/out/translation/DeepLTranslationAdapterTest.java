package de.anashabib.lyricsync.catalog.adapter.out.translation;

import de.anashabib.lyricsync.catalog.application.port.out.TranslationException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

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
    void callsNobodyWithoutAKey() {
        assertThatThrownBy(() -> adapter(" ").translate(Collections.nCopies(1, "Müde"), ""))
                .isInstanceOf(TranslationException.class).hasMessageContaining("DEEPL_API_KEY");
        deepl.verify();
    }

    private DeepLTranslationAdapter adapter(String key) {
        return new DeepLTranslationAdapter(http.baseUrl("https://deepl.test").build(), key, 500_000, Duration.ZERO);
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
