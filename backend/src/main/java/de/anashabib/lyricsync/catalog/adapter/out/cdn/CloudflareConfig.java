package de.anashabib.lyricsync.catalog.adapter.out.cdn;

import de.anashabib.lyricsync.catalog.application.port.out.SharedCachePort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
class CloudflareConfig {

    @Bean
    SharedCachePort sharedCache(@Value("${app.cdn.cloudflare.base-url}") String baseUrl,
                                @Value("${app.cdn.cloudflare.zone-id}") String zoneId,
                                @Value("${app.cdn.cloudflare.purge-token}") String token) {
        if (zoneId.isBlank() && token.isBlank()) {
            return () -> { }; // no Cloudflare in front of us, as on a developer's computer
        }
        if (zoneId.isBlank() || token.isBlank()) {
            throw new IllegalStateException("CLOUDFLARE_ZONE_ID and CLOUDFLARE_PURGE_TOKEN belong together: set both or none");
        }
        var http = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        http.setReadTimeout(Duration.ofSeconds(10));
        return new CloudflareCacheAdapter(RestClient.builder().baseUrl(baseUrl).requestFactory(http)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token.strip()).build(), zoneId.strip());
    }
}
