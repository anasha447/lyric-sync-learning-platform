package de.anashabib.lyricsync.catalog;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Cloudflare's purge address on a free local port. Remembers what it was asked. */
public class FakeCloudflare {

    public record Purge(String path, String authorization, String body) {
    }

    private final List<Purge> purges = new CopyOnWriteArrayList<>();
    private final HttpServer server;
    private volatile int status = 200;
    private volatile String answer = "{\"success\": true}";
    private volatile Runnable onPurge = () -> { };

    public FakeCloudflare() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/", exchange -> {
            onPurge.run();
            purges.add(new Purge(exchange.getRequestMethod() + " " + exchange.getRequestURI(),
                    exchange.getRequestHeaders().getFirst("Authorization"),
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (var out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
    }

    public String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    public List<Purge> purges() {
        return purges;
    }

    public void answers(int status, String body) {
        this.status = status;
        this.answer = body;
    }

    public void onPurge(Runnable action) {
        this.onPurge = action;
    }

    public void reset() {
        answers(200, "{\"success\": true}");
        onPurge(() -> { });
        purges.clear();
    }

    public void stop() {
        server.stop(0);
    }
}
