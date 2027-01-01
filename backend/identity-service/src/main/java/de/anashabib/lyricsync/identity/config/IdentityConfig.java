package de.anashabib.lyricsync.identity.config;

import de.anashabib.lyricsync.identity.domain.password.PasswordRule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.stream.Collectors;

@Configuration
class IdentityConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    PasswordRule passwordRule(@Value("classpath:common-passwords.txt") Resource common) throws IOException {
        return new PasswordRule(common.getContentAsString(StandardCharsets.UTF_8).lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .collect(Collectors.toSet()));
    }
}
