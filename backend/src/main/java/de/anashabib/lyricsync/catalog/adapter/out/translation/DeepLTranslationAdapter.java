package de.anashabib.lyricsync.catalog.adapter.out.translation;

import de.anashabib.lyricsync.catalog.application.port.out.TranslationException;
import de.anashabib.lyricsync.catalog.application.port.out.TranslationPort;
import com.fasterxml.jackson.annotation.JsonProperty;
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
import java.util.function.Supplier;

/**
 * DeepL API Free. Before sending anything it asks DeepL how much of the month's quota is used, and sends
 * nothing that would go over it. Only the lines count; the context is free.
 */
class DeepLTranslationAdapter implements TranslationPort {

    private static final int LINES_PER_REQUEST = 50;
    private static final int MAX_CONTEXT = 10_000; // a request may have 128 KiB

    private final RestClient deepl;
    private final String apiKey;
    private final long monthlyCharacters;
    private final RetryTemplate retry;

    DeepLTranslationAdapter(RestClient deepl, String apiKey, long monthlyCharacters, Duration firstPause) {
        this.deepl = deepl;
        this.apiKey = apiKey;
        this.monthlyCharacters = monthlyCharacters;
        // only what DeepL calls temporary; after a lost connection the lines may have been counted already
        this.retry = new RetryTemplate(RetryPolicy.builder().maxRetries(2).delay(firstPause).multiplier(3)
                .includes(HttpClientErrorException.TooManyRequests.class, HttpServerErrorException.class).build());
    }

    @Override
    public List<String> translate(List<String> lines, String songText) {
        if (apiKey.isBlank()) {
            throw new TranslationException("DEEPL_API_KEY is not set");
        }
        requireQuota(lines);
        String context = songText.substring(0, Math.min(songText.length(), MAX_CONTEXT));
        List<String> translated = new ArrayList<>();
        for (int from = 0; from < lines.size(); from += LINES_PER_REQUEST) {
            translated.addAll(send(lines.subList(from, Math.min(from + LINES_PER_REQUEST, lines.size())), context));
        }
        return translated;
    }

    private void requireQuota(List<String> lines) {
        Usage usage = call(() -> deepl.get().uri("/v2/usage")
                .header(HttpHeaders.AUTHORIZATION, authorization())
                .retrieve().body(Usage.class));
        long needed = lines.stream().mapToLong(line -> line.codePointCount(0, line.length())).sum(); // as DeepL counts
        long limit = Math.min(usage.limit(), monthlyCharacters);
        if (usage.count() + needed > limit) {
            throw new TranslationException("%d more characters don't fit: %d of %d are used this month"
                    .formatted(needed, usage.count(), limit));
        }
    }

    private List<String> send(List<String> lines, String context) {
        // "0": a line is one sentence, whatever its punctuation says
        Request request = new Request(lines, "DE", "EN-US", "0", context);
        Response response = call(() -> deepl.post().uri("/v2/translate")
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

    private <T> T call(Supplier<T> request) {
        try {
            return retry.execute(request::get);
        } catch (RetryException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RestClientResponseException answer) {
                throw new TranslationException("DeepL answered " + answer.getStatusCode().value(), answer);
            }
            if (cause instanceof RestClientException) {
                throw new TranslationException("DeepL can't be reached", cause);
            }
            throw new IllegalStateException(cause);
        }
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
