package de.anashabib.lyricsync.catalog.adapter.out.translation;

import de.anashabib.lyricsync.catalog.application.port.out.TranslationPort;
import de.anashabib.lyricsync.catalog.application.port.out.exception.TranslationException;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;

/**
 * DeepL API Free. Before sending anything it asks DeepL how many characters are used, and sends nothing
 * that would go over the limit. They don't come back each month. Only the lines count; the context is free.
 */
@Slf4j
class DeepLTranslationAdapter implements TranslationPort {

    private static final int LINES_PER_REQUEST = 50;
    private static final int MAX_CONTEXT = 10_000; // a request may have 128 KiB

    private final RestClient deepl;
    private final String apiKey;
    private final long maxCharacters;
    private final CircuitBreaker breaker;
    private final Duration patience; // for one song; a request that has started may still end
    private final RetryTemplate retry;

    DeepLTranslationAdapter(RestClient deepl, String apiKey, long maxCharacters, CircuitBreaker breaker,
                            Duration patience, Duration firstPause) {
        this.deepl = deepl;
        this.apiKey = apiKey;
        this.maxCharacters = maxCharacters;
        this.breaker = breaker;
        this.patience = patience;
        // only what DeepL calls temporary; after a lost connection the lines may have been counted already
        this.retry = new RetryTemplate(RetryPolicy.builder().maxRetries(2).delay(firstPause).multiplier(3)
                .includes(HttpClientErrorException.TooManyRequests.class, HttpServerErrorException.class).build());
    }

    @Override
    public List<String> translate(List<String> lines, String songText) {
        if (apiKey.isBlank()) {
            throw new TranslationException("DEEPL_API_KEY is not set");
        }
        long start = System.nanoTime();
        BooleanSupplier late = () -> System.nanoTime() - start > patience.toNanos();
        requireQuota(lines, late);
        String context = songText.substring(0, Math.min(songText.length(), MAX_CONTEXT));
        List<String> translated = new ArrayList<>();
        for (int from = 0; from < lines.size(); from += LINES_PER_REQUEST) {
            translated.addAll(send(lines.subList(from, Math.min(from + LINES_PER_REQUEST, lines.size())), context, late));
        }
        return translated;
    }

    private void requireQuota(List<String> lines, BooleanSupplier late) {
        Usage usage = call(late, () -> deepl.get().uri("/v2/usage")
                .header(HttpHeaders.AUTHORIZATION, authorization())
                .retrieve().body(Usage.class));
        long needed = lines.stream().mapToLong(line -> line.codePointCount(0, line.length())).sum(); // as DeepL counts
        long limit = Math.min(usage.limit(), maxCharacters);
        long after = usage.count() + needed;
        if (after > limit) {
            throw new TranslationException("%d more characters don't fit: %d of %d are used"
                    .formatted(needed, usage.count(), limit));
        }
        if (after >= limit * 0.8) {
            log.warn("DeepL: {} of our {} characters are used after this song", after, limit);
        }
    }

    private List<String> send(List<String> lines, String context, BooleanSupplier late) {
        // "0": a line is one sentence, whatever its punctuation says
        Request request = new Request(lines, "DE", "EN-US", "0", context);
        Response response = call(late, () -> deepl.post().uri("/v2/translate")
                .header(HttpHeaders.AUTHORIZATION, authorization())
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve().body(Response.class));
        if (response.translations().size() != lines.size()) {
            throw new TranslationException("DeepL sent %d translations for %d lines"
                    .formatted(response.translations().size(), lines.size()));
        }
        return response.translations().stream().map(Translation::text).toList();
    }

    private <T> T call(BooleanSupplier late, Supplier<T> request) {
        try {
            return retry.execute(() -> {
                if (late.getAsBoolean()) {
                    throw new TranslationException("DeepL took longer than %d seconds".formatted(patience.toSeconds()));
                }
                return breaker.executeSupplier(request); // every try counts
            });
        } catch (RetryException e) {
            Throwable cause = e.getCause();
            if (cause instanceof TranslationException tooLate) {
                throw tooLate;
            }
            if (cause instanceof CallNotPermittedException) {
                throw new TranslationException("DeepL failed too often and gets a pause", cause);
            }
            if (cause instanceof RestClientResponseException answer) {
                throw new TranslationException("DeepL answered " + answer.getStatusCode().value(), answer);
            }
            if (cause instanceof RestClientException) {
                throw new TranslationException("DeepL can't be reached", cause);
            }
            throw new IllegalStateException(cause);
        }
    }

    /** No answer, overloaded or broken. A refused key (403) or used-up characters (456) are not. */
    static boolean isOutage(Throwable problem) {
        return problem instanceof RestClientResponseException answer
                ? answer.getStatusCode().is5xxServerError() || answer.getStatusCode().value() == 429
                : problem instanceof RestClientException;
    }

    private String authorization() {
        return "DeepL-Auth-Key " + apiKey;
    }

    private record Usage(@JsonProperty("character_count") long count, @JsonProperty("character_limit") long limit) {
    }

    private record Request(List<String> text, @JsonProperty("source_lang") String sourceLanguage,
                           @JsonProperty("target_lang") String targetLanguage,
                           @JsonProperty("split_sentences") String splitSentences, String context) {
    }

    private record Response(List<Translation> translations) {
    }

    private record Translation(String text) {
    }
}
