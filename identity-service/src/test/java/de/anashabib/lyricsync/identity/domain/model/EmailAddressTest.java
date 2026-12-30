package de.anashabib.lyricsync.identity.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class EmailAddressTest {

    @Test
    void hasOneSpelling() {
        assertThat(EmailAddress.of("  Anna@Example.COM ")).contains(new EmailAddress("anna@example.com"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "anna", "anna@", "@example.com", "anna@example", "an na@example.com", "a@b@example.com", "anna@example..com"})
    void refusesTypingMistakes(String text) {
        assertThat(EmailAddress.of(text)).isEmpty();
    }

    @Test
    void staysFastOnALongText() {
        assertThat(EmailAddress.of("a@" + "a.".repeat(100_000))).isEmpty();
    }
}
