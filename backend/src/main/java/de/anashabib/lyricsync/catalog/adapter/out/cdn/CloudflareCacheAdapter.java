package de.anashabib.lyricsync.catalog.adapter.out.cdn;

import de.anashabib.lyricsync.catalog.application.port.out.SharedCachePort;
import de.anashabib.lyricsync.catalog.application.usecase.LibraryCopies;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/** Asks Cloudflare to delete every answer that carries our tag. */
@RequiredArgsConstructor
class CloudflareCacheAdapter implements SharedCachePort {

    private final RestClient cloudflare;
    private final String zoneId;

    @Override
    public void clear() {
        Answer answer = cloudflare.post().uri("/client/v4/zones/{zone}/purge_cache", zoneId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("tags", List.of(LibraryCopies.TAG)))
                .retrieve().body(Answer.class); // throws for 4xx and 5xx
        if (answer == null || !answer.success()) {
            throw new IllegalStateException("Cloudflare didn't delete its copies");
        }
    }

    record Answer(boolean success) {
    }
}
