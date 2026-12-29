package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.LibraryChange;
import de.anashabib.lyricsync.catalog.application.port.out.SharedCachePort;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.CacheManager;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;

/**
 * Every copy of the published library outside the database: where it is, how long it may live, and how it
 * is cleared (ADR-0011). A change clears all of it, not single entries: it touches the song and every list
 * page the song appears on, and changes are rare.
 */
@Component
@RequiredArgsConstructor
public class LibraryCopies {

    public static final String SONGS = "publishedSongs";
    public static final String PAGES = "publishedSongPages";

    /** Only a safety net: a change clears our memory at once. */
    public static final Duration IN_OUR_MEMORY = Duration.ofMinutes(10);
    /** We can't clear a browser, so it asks again soon, and may show its copy while it asks. */
    public static final Duration IN_THE_BROWSER = Duration.ofMinutes(1);
    public static final Duration IN_THE_BROWSER_WHILE_ASKING = Duration.ofMinutes(10);
    public static final Duration AT_CLOUDFLARE = Duration.ofDays(1);
    public static final Duration AT_CLOUDFLARE_WHILE_WE_ARE_DOWN = Duration.ofDays(7);
    /** On every answer Cloudflare may keep, so one request deletes them all. */
    public static final String TAG = "library";

    private final CacheManager memory;
    private final SharedCachePort cloudflare;

    /** Right after the commit. Earlier, a request in between could read the old row and store it again. */
    @TransactionalEventListener(fallbackExecution = true)
    public void clearMemory(LibraryChange change) {
        memory.getCacheNames().forEach(name -> memory.getCache(name).clear());
    }

    /**
     * In the background, and from the outbox again every minute until Cloudflare has done it. Memory goes first,
     * every time: otherwise Cloudflare could fetch the old copy from us and keep it for a day.
     */
    @Async
    @TransactionalEventListener
    public void clearEverywhere(LibraryChange change) {
        clearMemory(change);
        cloudflare.clear();
    }
}
