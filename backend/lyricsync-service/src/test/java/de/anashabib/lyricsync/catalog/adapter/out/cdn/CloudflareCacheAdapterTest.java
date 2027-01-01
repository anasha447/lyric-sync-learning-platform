package de.anashabib.lyricsync.catalog.adapter.out.cdn;

import de.anashabib.lyricsync.catalog.FakeCloudflare;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CloudflareCacheAdapterTest {

    private final FakeCloudflare cloudflare = new FakeCloudflare();
    private final CloudflareConfig config = new CloudflareConfig();

    @AfterEach
    void stop() {
        cloudflare.stop();
    }

    @Test
    void asksCloudflareToDeleteEverythingWithOurTag() {
        config.sharedCache(cloudflare.url(), "zone-1", "secret").clear();

        assertThat(cloudflare.purges()).containsExactly(new FakeCloudflare.Purge(
                "POST /client/v4/zones/zone-1/purge_cache", "Bearer secret", "{\"tags\":[\"library\"]}"));
    }

    @Test
    void aRefusalIsAnErrorSoTheOutboxTriesAgain() {
        var cache = config.sharedCache(cloudflare.url(), "zone-1", "secret");

        cloudflare.answers(429, "{\"success\": false}");
        assertThatThrownBy(cache::clear).hasMessageContaining("429");
        cloudflare.answers(200, "{\"success\": false}");
        assertThatThrownBy(cache::clear).hasMessageContaining("Cloudflare");
    }

    @Test
    void withoutATokenNothingIsSent() {
        config.sharedCache(cloudflare.url(), "", "").clear();

        assertThat(cloudflare.purges()).isEmpty();
    }

    @Test
    void halfASetupStopsTheStart() {
        assertThatThrownBy(() -> config.sharedCache(cloudflare.url(), "", "secret"))
                .hasMessageContaining("CLOUDFLARE_ZONE_ID").hasMessageNotContaining("secret");
        assertThatThrownBy(() -> config.sharedCache(cloudflare.url(), "zone-1", ""))
                .hasMessageContaining("CLOUDFLARE_PURGE_TOKEN");
    }
}
