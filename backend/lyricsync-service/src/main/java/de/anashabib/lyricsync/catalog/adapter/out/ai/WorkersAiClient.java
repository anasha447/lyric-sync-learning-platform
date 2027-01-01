package de.anashabib.lyricsync.catalog.adapter.out.ai;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A language model on Cloudflare Workers AI. On the free plan calls fail when the day's share is used up; they
 * never cost money. Every question was measured with this model (PROJECT_SPEC 7.10): change either only with a
 * new measurement.
 */
@RequiredArgsConstructor
class WorkersAiClient {

    private final RestClient cloudflare;
    private final String accountId;
    private final String model;
    private final CircuitBreaker breaker;
    private final JsonMapper json = new JsonMapper();

    boolean isSetUp() {
        return !accountId.isEmpty();
    }

    /**
     * @param form the JSON schema of the answer, or null
     * @return the JSON object in the answer, or nothing if it isn't readable
     */
    Optional<JsonNode> ask(String task, String text, int maxTokens, Map<String, Object> form) {
        // no "thinking": it used 13 times as much and ran into the limit before it answered
        var request = new Request(List.of(new Message("system", task), new Message("user", text)), 0, maxTokens,
                Map.of("enable_thinking", false), form == null ? null
                : Map.of("type", "json_schema", "json_schema", Map.of("name", "answer", "strict", true, "schema", form)));
        JsonNode response = breaker.executeSupplier(() -> cloudflare.post()
                .uri("/client/v4/accounts/" + accountId + "/ai/run/" + model)
                .contentType(MediaType.APPLICATION_JSON).body(request).retrieve().body(JsonNode.class));
        String answer = response == null ? "" : response.at("/result/choices/0/message/content").asString("");
        try {
            // the model may wrap its JSON in other text
            return Optional.of(json.readTree(answer.substring(Math.max(answer.indexOf('{'), 0), answer.lastIndexOf('}') + 1)))
                    .filter(JsonNode::isObject);
        } catch (JacksonException | IndexOutOfBoundsException e) {
            return Optional.empty();
        }
    }

    static boolean isOutage(Throwable problem) {
        return problem instanceof RestClientResponseException answer
                ? answer.getStatusCode().is5xxServerError() || answer.getStatusCode().value() == 429
                : problem instanceof RestClientException;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record Request(List<Message> messages, int temperature, @JsonProperty("max_completion_tokens") int maxTokens,
                           @JsonProperty("chat_template_kwargs") Map<String, Boolean> template,
                           @JsonProperty("response_format") Map<String, Object> form) {
    }

    private record Message(String role, String content) {
    }
}
