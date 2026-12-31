package de.anashabib.lyricsync.catalog;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** The two DeepL addresses the backend uses, on a free local port. "Translates" to capitals. Also plays the AI: every case is Akkusativ, and the lyrics are what the test says. */
class FakeDeepL {

    private final JsonMapper json = new JsonMapper();
    private final AtomicInteger translateRequests = new AtomicInteger();
    private final HttpServer server;
    private volatile long used;
    private volatile String problems = "[]";
    private volatile int aiStatus = 200;

    FakeDeepL() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/v2/usage", exchange ->
                answer(exchange, Map.of("character_count", used, "character_limit", 500_000)));
        server.createContext("/v2/translate", exchange -> {
            translateRequests.incrementAndGet();
            List<Map<String, String>> translations = json.readTree(exchange.getRequestBody().readAllBytes())
                    .get("text").valueStream()
                    .map(line -> Map.of("text", line.asString().toUpperCase(Locale.GERMAN))).toList();
            answer(exchange, Map.of("translations", translations));
        });
        server.createContext("/client/v4/accounts/acc/ai/run/", exchange -> {
            boolean aboutLyrics = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).contains("speech recognition");
            answer(exchange, aboutLyrics ? aiStatus : 200, Map.of("result", Map.of("choices", List.of(Map.of("message", Map.of("content",
                    aboutLyrics ? "{\"problems\": " + problems + "}" : "{\"1\": \"A\"}"))))));
        });
        server.start();
    }

    String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    void quotaIsUsedUp() {
        used = 500_000;
    }

    int translateRequests() {
        return translateRequests.get();
    }

    void marksInLyrics(String problems) {
        this.problems = problems;
    }

    void lyricsCheckFails() {
        aiStatus = 400; // no outage, so the circuit breaker stays closed for the other tests
    }

    void reset() {
        used = 0;
        problems = "[]";
        aiStatus = 200;
        translateRequests.set(0);
    }

    void stop() {
        server.stop(0);
    }

    private void answer(HttpExchange exchange, Object body) throws IOException {
        answer(exchange, 200, body);
    }

    private void answer(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = json.writeValueAsString(body).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
