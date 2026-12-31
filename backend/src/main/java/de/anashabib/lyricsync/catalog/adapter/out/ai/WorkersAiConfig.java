package de.anashabib.lyricsync.catalog.adapter.out.ai;

import de.anashabib.lyricsync.catalog.application.port.out.SecondOpinionPort;
import de.anashabib.lyricsync.catalog.domain.model.enums.SecondOpinion;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Collections;

@Configuration
class WorkersAiConfig {

    @Bean
    SecondOpinionPort secondOpinion(@Value("${app.ai.cloudflare.base-url}") String baseUrl,
                                    @Value("${app.ai.cloudflare.account-id}") String accountId,
                                    @Value("${app.ai.cloudflare.token}") String token,
                                    @Value("${app.ai.cloudflare.model}") String model,
                                    CircuitBreakerRegistry circuitBreakers) {
        if (accountId.isBlank() && token.isBlank()) {
            return lines -> lines.stream().map(line -> Collections.<SecondOpinion>nCopies(line.questions().size(), null)).toList();
        }
        if (accountId.isBlank() || token.isBlank()) {
            throw new IllegalStateException("CLOUDFLARE_ACCOUNT_ID and CLOUDFLARE_AI_TOKEN belong together: set both or none");
        }
        var http = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        http.setReadTimeout(Duration.ofSeconds(30)); // 30 lines took 2 to 8 seconds
        return new WorkersAiAdapter(RestClient.builder().baseUrl(baseUrl).requestFactory(http)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token.strip()).build(),
                accountId.strip(), model, breaker(circuitBreakers));
    }

    static CircuitBreaker breaker(CircuitBreakerRegistry registry) {
        return registry.circuitBreaker("workers-ai", CircuitBreakerConfig.from(registry.getDefaultConfig())
                .recordException(WorkersAiAdapter::isOutage).build());
    }
}
