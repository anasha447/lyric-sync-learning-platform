package de.anashabib.lyricsync.catalog.adapter.out.storage;

import de.anashabib.lyricsync.catalog.application.port.out.MediaStoragePort;
import de.anashabib.lyricsync.catalog.application.port.out.exception.MediaStorageException;
import de.anashabib.lyricsync.catalog.application.port.out.exception.MediaStorageUnavailableException;
import de.anashabib.lyricsync.catalog.domain.model.MediaKey;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.time.Duration;
import java.util.function.Supplier;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.exception.SdkServiceException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

/**
 * Audio and covers in Cloudflare R2, through R2's S3-compatible API. Browsers fetch it from the bucket's
 * public domain behind Cloudflare's CDN, never through the backend (ADR-0005, ADR-0011).
 */
public class R2MediaStorageAdapter implements MediaStoragePort {

    // the key is the file's SHA-256: the bytes behind a URL never change, so caches may keep them forever
    static final String CACHE_FOREVER = "public, max-age=31536000, immutable";

    private final S3Client s3;
    private final String bucket;
    private final CircuitBreaker breaker;
    private final Duration patience; // for everything but the upload itself, which has the client's longer limit

    R2MediaStorageAdapter(S3Client s3, String bucket, CircuitBreaker breaker, Duration patience) {
        this.s3 = s3;
        this.bucket = bucket;
        this.breaker = breaker;
        this.patience = patience;
    }

    @Override
    public boolean store(MediaKey key, byte[] content) {
        // asked first, so an R2 that is down is noticed within the short limit
        if (call("look for", key, () -> exists(key))) {
            return false; // same hash, same bytes: already there
        }
        call("store", key, () -> s3.putObject(put -> put.bucket(bucket).key(key.value())
                        .contentType(key.contentType())
                        .cacheControl(CACHE_FOREVER),
                RequestBody.fromBytes(content)));
        return true;
    }

    @Override
    public void delete(MediaKey key) {
        // a missing key counts as success
        call("delete", key, () -> s3.deleteObject(del -> del.bucket(bucket).key(key.value())
                .overrideConfiguration(limit -> limit.apiCallTimeout(patience))));
    }

    private <T> T call(String action, MediaKey key, Supplier<T> request) {
        try {
            return breaker.executeSupplier(request);
        } catch (CallNotPermittedException e) {
            throw new MediaStorageUnavailableException("R2 failed too often and gets a pause: " + key.value(), e);
        } catch (SdkException e) {
            String message = "Failed to %s a file in R2: %s".formatted(action, key.value());
            throw isOutage(e) ? new MediaStorageUnavailableException(message, e) : new MediaStorageException(message, e);
        }
    }

    /** No answer, too slow, overloaded or broken. An answer such as 403 is a mistake in our settings. */
    static boolean isOutage(Throwable problem) {
        return problem instanceof SdkServiceException answer
                ? answer.statusCode() >= 500 || answer.statusCode() == 429
                : problem instanceof SdkException;
    }

    private boolean exists(MediaKey key) {
        try {
            s3.headObject(head -> head.bucket(bucket).key(key.value())
                    .overrideConfiguration(limit -> limit.apiCallTimeout(patience)));
            return true;
        } catch (NoSuchKeyException e) {
            return false;
        }
    }
}
