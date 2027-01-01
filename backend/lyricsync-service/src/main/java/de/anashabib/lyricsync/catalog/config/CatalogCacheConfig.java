package de.anashabib.lyricsync.catalog.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import de.anashabib.lyricsync.catalog.application.usecase.LibraryCopies;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
public class CatalogCacheConfig {

    // fixed names: a typo in a @Cacheable fails instead of quietly creating a new cache
    @Bean
    CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager(LibraryCopies.SONGS, LibraryCopies.PAGES);
        manager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(500)
                .expireAfterWrite(LibraryCopies.IN_OUR_MEMORY)
                .recordStats()); // feeds cache_gets_total{result="hit|miss"} to Prometheus
        return manager;
    }
}
