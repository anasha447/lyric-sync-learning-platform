package de.anashabib.lyricsync.catalog.adapter.out.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.sun.net.httpserver.HttpServer;
import de.anashabib.lyricsync.catalog.application.port.out.exception.MediaStorageException;
import de.anashabib.lyricsync.catalog.application.port.out.exception.MediaStorageUnavailableException;
import de.anashabib.lyricsync.catalog.config.OutsideServicesConfig;
import de.anashabib.lyricsync.catalog.domain.model.AudioKey;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** What happens when R2 is slow, broken or refuses us. A small local server plays R2. */
class R2OutageTest {

    private static final byte[] AUDIO = {'I', 'D', '3', 1};
    private static final AudioKey KEY = AudioKey.ofMp3(AUDIO);

    private final AtomicInteger requests = new AtomicInteger();
    private final CountDownLatch end = new CountDownLatch(1);
    private volatile int answer; // 0: no answer at all
    private HttpServer r2;
    private CircuitBreaker breaker;
    private R2MediaStorageAdapter adapter;

    @BeforeEach
    void start() throws IOException {
        r2 = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        r2.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        r2.createContext("/", exchange -> {
            requests.incrementAndGet();
            if (answer == 0) {
                waitForTheEnd();
            }
            exchange.sendResponseHeaders(answer == 0 ? 500 : answer, -1);
            exchange.close();
        });
        r2.start();
        breaker = R2StorageConfig.breaker(OutsideServicesConfig.newRegistry());
        adapter = adapter(Duration.ofSeconds(30)); // long: a busy computer must not look like an outage
    }

    private R2MediaStorageAdapter adapter(Duration patience) {
        return new R2MediaStorageAdapter(
                R2StorageConfig.s3Client("http://localhost:" + r2.getAddress().getPort(), "key", "secret"),
                "audio", breaker, patience);
    }

    @AfterEach
    void stop() {
        end.countDown();
        r2.stop(0);
    }

    @Test
    void doesNotWaitLongForAServerThatNeverAnswers() {
        answer = 0;

        // less than the 10 seconds after which the connection would give up by itself
        assertTimeoutPreemptively(Duration.ofSeconds(8), () ->
                assertThatThrownBy(() -> adapter(Duration.ofMillis(400)).store(KEY, AUDIO)).isInstanceOf(MediaStorageUnavailableException.class));
    }

    @Test
    void asksNobodyWhileTheBreakerIsOpenAndTriesAgainLater() {
        answer = 503;
        for (int upload = 0; upload < 5; upload++) {
            assertThatThrownBy(() -> adapter.store(KEY, AUDIO)).isInstanceOf(MediaStorageUnavailableException.class);
        }
        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        int before = requests.get();
        assertThatThrownBy(() -> adapter.store(KEY, AUDIO)).isInstanceOf(MediaStorageUnavailableException.class);
        assertThatThrownBy(() -> adapter.delete(KEY)).isInstanceOf(MediaStorageUnavailableException.class);
        assertThat(requests).hasValue(before);

        breaker.transitionToHalfOpenState(); // what the breaker does by itself after a minute
        answer = 200;
        assertThat(adapter.store(KEY, AUDIO)).isFalse(); // R2 says the file is there
        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void aWrongKeyIsNoOutage() {
        answer = 403;
        for (int upload = 0; upload < 10; upload++) {
            assertThatThrownBy(() -> adapter.store(KEY, AUDIO))
                    .isInstanceOf(MediaStorageException.class).isNotInstanceOf(MediaStorageUnavailableException.class);
        }
        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    private void waitForTheEnd() {
        try {
            end.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
