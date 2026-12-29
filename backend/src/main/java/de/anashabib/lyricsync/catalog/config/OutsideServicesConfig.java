package de.anashabib.lyricsync.catalog.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Circuit breakers for services we don't run ourselves. When half of the last calls failed, a breaker opens:
 * calls fail at once instead of waiting. After a minute one call may test the service again.
 */
@Slf4j
@Configuration
public class OutsideServicesConfig {

    @Bean
    CircuitBreakerRegistry circuitBreakers() {
        return newRegistry();
    }

    @Bean
    MeterBinder circuitBreakerMetrics(CircuitBreakerRegistry circuitBreakers) {
        return TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(circuitBreakers)::bindTo;
    }

    public static CircuitBreakerRegistry newRegistry() {
        CircuitBreakerRegistry registry = CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .slidingWindowSize(10) // calls, not seconds: we make few of them
                .minimumNumberOfCalls(5)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofMinutes(1))
                .permittedNumberOfCallsInHalfOpenState(1)
                .build());
        registry.getEventPublisher().onEntryAdded(added -> added.getAddedEntry().getEventPublisher()
                .onStateTransition(change -> log.warn("Circuit breaker {}: {}",
                        change.getCircuitBreakerName(), change.getStateTransition())));
        return registry;
    }
}
