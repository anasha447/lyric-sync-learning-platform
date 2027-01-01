package de.anashabib.lyricsync.identity;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

/** Postgres and RabbitMQ like in compose.yaml, and a clock that tests can move. */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:16-alpine");
    }

    // only Flyway is the owner; the app signs in as its own restricted user, so a missing right fails a test
    @Bean
    DynamicPropertyRegistrar settings(PostgreSQLContainer postgres, FakeGoogle google) {
        return registry -> {
            registry.add("spring.datasource.url", postgres::getJdbcUrl);
            registry.add("spring.flyway.user", postgres::getUsername);
            registry.add("spring.flyway.password", postgres::getPassword);
            registry.add("app.tokens.allow-temporary-key", () -> true);
            registry.add("app.mail.to-log", () -> true);
            registry.add("app.google.client-id", () -> FakeGoogle.CLIENT);
            registry.add("app.google.client-secret", () -> "for-tests-only");
            registry.add("app.google.token-uri", () -> google.address("/token"));
            registry.add("app.google.keys-uri", () -> google.address("/keys"));
        };
    }

    @Bean
    FakeGoogle google() {
        return new FakeGoogle();
    }

    @Bean
    @ServiceConnection
    RabbitMQContainer rabbitmq() {
        return new RabbitMQContainer("rabbitmq:4.3.6-management-alpine");
    }

    @Bean
    @Primary
    FakeMails fakeMails() {
        return new FakeMails();
    }

    @Bean
    @Primary
    MovableClock movableClock() {
        return new MovableClock();
    }
}
