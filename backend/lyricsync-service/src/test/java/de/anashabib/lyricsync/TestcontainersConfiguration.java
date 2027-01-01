package de.anashabib.lyricsync;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

/**
 * Postgres and RabbitMQ for full-context tests. Import it instead of declaring containers in every test class.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:16-alpine");
    }

    // Not a @ServiceConnection: that would sign the app in as the owner. Like in compose.yaml, only Flyway is
    // the owner, and the app uses its own restricted user, so a missing right fails a test.
    @Bean
    DynamicPropertyRegistrar databaseUsers(PostgreSQLContainer postgres) {
        return registry -> {
            registry.add("spring.datasource.url", postgres::getJdbcUrl);
            registry.add("spring.flyway.user", postgres::getUsername);
            registry.add("spring.flyway.password", postgres::getPassword);
            registry.add("app.login.keys-url", TestLogin::keysUrl);
        };
    }

    @Bean
    @ServiceConnection
    RabbitMQContainer rabbitmq() {
        return new RabbitMQContainer("rabbitmq:4.3.6-management-alpine"); // the version in compose.yaml
    }
}
