package de.anashabib.lyricsync.catalog.adapter.out.translation;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
class DeepLConfig {

    @Bean
    DeepLTranslationAdapter deepLTranslationAdapter(
            @Value("${app.translation.deepl.base-url}") String baseUrl,
            @Value("${app.translation.deepl.api-key}") String apiKey,
            @Value("${app.translation.deepl.max-characters}") long maxCharacters,
            CircuitBreakerRegistry circuitBreakers) {
        return new DeepLTranslationAdapter(client(baseUrl, Duration.ofSeconds(20)), apiKey.strip(), maxCharacters,
                breaker(circuitBreakers), Duration.ofMinutes(1), Duration.ofSeconds(1));
    }

    static RestClient client(String baseUrl, Duration requestLimit) {
        var http = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        http.setReadTimeout(requestLimit);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(http).build();
    }

    static CircuitBreaker breaker(CircuitBreakerRegistry registry) {
        return registry.circuitBreaker("deepl", CircuitBreakerConfig.from(registry.getDefaultConfig())
                .recordException(DeepLTranslationAdapter::isOutage).build());
    }
}
