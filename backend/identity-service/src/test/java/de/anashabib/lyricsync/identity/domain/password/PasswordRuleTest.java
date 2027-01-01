package de.anashabib.lyricsync.identity.domain.password;

import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordRuleTest {

    private final PasswordRule rule = new PasswordRule(Set.of("password", "1qaz2wsx", "qwerty"));
    private final EmailAddress anna = new EmailAddress("anna.schmidt@example.com");

    @ParameterizedTest
    @ValueSource(strings = {"lindenbaum42", "4Brunnen2", "über7straße7", "a1b2cdef", "Tor am Brunnen 12!"})
    void sixLettersAndTwoNumbersAreEnough(String password) {
        assertThat(rule.problemsOf(password, anna)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "linde12     | Add 1 more letter.",
            "ab12        | Add 4 more letters.",
            "lindenbaum1 | Add 1 more number.",
            "lindenbaum  | Add 2 more numbers.",
    })
    void saysExactlyWhatIsMissing(String password, String message) {
        assertThat(rule.problemsOf(password, anna)).containsExactly(message);
    }

    @Test
    void namesEveryProblemAtOnce() {
        assertThat(rule.problemsOf("", anna)).containsExactly("Add 6 more letters.", "Add 2 more numbers.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"password12", "Password2026!", "12password", "1qaz2wsx", "QWERTY99"})
    void refusesCommonPasswordsAlsoWithNumbersAround(String password) {
        assertThat(rule.problemsOf(password, anna)).singleElement().asString().contains("very common");
    }

    @ParameterizedTest
    @CsvSource({
            "schmidt1987,        anna.schmidt@example.com, schmidt",
            "ichbinANNA12,       anna.schmidt@example.com, anna",
            "anna.schmidt12,     anna.schmidt@example.com, anna.schmidt",
            "alibaba12,          ali@example.com,          ali",
            "mueller77x,         mueller77@example.com,    mueller77",
    })
    void refusesTheNameFromTheEmailAddress(String password, String email, String name) {
        assertThat(rule.problemsOf(password, new EmailAddress(email)))
                .containsExactly("Your password contains \"" + name + "\" from your email address. Choose one without it.");
    }

    @ParameterizedTest
    @CsvSource({
            "bananabrot12, ana.lopez@example.com",  // a short part is inside too many words
            "lindenbaum42, li@example.com",
            "beispiel2026, anna@beispiel.de",       // only what stands before the @
    })
    void doesNotRefuseWhatOnlyLooksLikeTheName(String password, String email) {
        assertThat(rule.problemsOf(password, new EmailAddress(email))).isEmpty();
    }

    @Test
    void countsBytesForTheLongestPassword() {
        assertThat(rule.problemsOf("linden42" + "x".repeat(64), anna)).isEmpty();
        assertThat(rule.problemsOf("linden42" + "x".repeat(65), anna)).singleElement().asString().contains("too long");
        assertThat(rule.problemsOf("linden42" + "ä".repeat(33), anna)).singleElement().asString().contains("too long");
    }

    @Test
    void worksWithoutAnEmailAddress() {
        assertThat(rule.problemsOf("lindenbaum42", null)).isEqualTo(List.of());
    }

    @Test
    void theSamePasswordFromTwoKeyboardsIsTheSame() {
        assertThat(PasswordRule.normalise("a\u0308pfel12")).isEqualTo("\u00e4pfel12");
    }
}
