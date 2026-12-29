package de.anashabib.lyricsync.dictionary;

import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.dictionary.application.port.in.ImportDictionaryUseCase;
import de.anashabib.lyricsync.dictionary.application.port.in.dto.ImportSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The whole import against a real Postgres, with real Wiktionary records. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DictionaryImportTest {

    private static final Path SAMPLE = Path.of("src/test/resources/dictionary/wiktionary-sample.jsonl");

    @Autowired
    ImportDictionaryUseCase importDictionary;

    @Autowired
    JdbcTemplate jdbc;

    @TempDir
    Path dir;

    @BeforeEach
    void emptyDictionary() {
        jdbc.update("DELETE FROM dictionary.dictionary_entry");
    }

    @Test
    void anInflectedWordLeadsToItsEntry() {
        importDictionary.importFrom(SAMPLE);

        assertThat(lemmasFor("ging")).containsExactly("gehen");
        assertThat(lemmasFor("Häusern")).containsExactly("Haus");
        assertThat(lemmasFor("schönsten")).contains("schön");
        assertThat(lemmasFor("GING")).as("a line may shout or start a sentence").containsExactly("gehen");
    }

    @Test
    void aSpellingFromSongsLeadsToTheUsualWord() {
        importDictionary.importFrom(SAMPLE);
        assertThat(lemmasFor("gehn")).containsExactly("gehen");
    }

    @Test
    void aPluralLeadsOnlyToTheNounItBelongsTo() {
        importDictionary.importFrom(SAMPLE);
        // das Tor (gate) has the plural Tore, der Tor (fool) has Toren
        assertThat(gendersFor("Tore")).containsExactly("NEUTER");
        assertThat(gendersFor("Toren")).contains("MASCULINE");
    }

    @Test
    void theThreeBandsStayThreeEntries() {
        importDictionary.importFrom(SAMPLE);
        assertThat(jdbc.queryForList("""
                SELECT gender FROM dictionary.dictionary_entry WHERE lemma = 'Band' AND part_of_speech = 'NOUN'
                """, String.class)).containsExactlyInAnyOrder("NEUTER", "MASCULINE", "FEMININE");
    }

    @Test
    void importingAgainChangesNothingAndKeepsTheIds() {
        // saved words will point at these ids, so an update of the dictionary must not replace them
        ImportSummary first = importDictionary.importFrom(SAMPLE);
        List<Map<String, Object>> before = everything();

        ImportSummary second = importDictionary.importFrom(SAMPLE);

        assertThat(second).isEqualTo(first);
        assertThat(everything()).isEqualTo(before);
    }

    @Test
    void anUpdatedMeaningReplacesTheOldOne() throws IOException {
        importDictionary.importFrom(file("Hund", "dog"));
        UUID id = idOf("Hund");

        importDictionary.importFrom(file("Hund", "hound"));

        assertThat(idOf("Hund")).isEqualTo(id);
        assertThat(meaningsOf(id)).containsExactly("hound");
    }

    @Test
    void entriesTheAdminWroteAreLeftAlone() throws IOException {
        jdbc.update("""
                INSERT INTO dictionary.dictionary_entry (lemma, part_of_speech, gender, meanings, source)
                VALUES ('Hund', 'NOUN', 'MASCULINE', ARRAY['dog (checked by hand)'], 'manual'),
                       ('Städtle', 'NOUN', 'NEUTER', ARRAY['little town (Swabian)'], 'manual')
                """);
        jdbc.update("""
                INSERT INTO dictionary.dictionary_form (form, entry_id, tags)
                SELECT 'Städtele', id, '{}' FROM dictionary.dictionary_entry WHERE lemma = 'Städtle'
                """);

        importDictionary.importFrom(file("Hund", "hound"));

        assertThat(meaningsOf(idOf("Hund"))).containsExactly("dog (checked by hand)");
        assertThat(lemmasFor("Hund")).containsExactly("Hund");
        assertThat(lemmasFor("Städtele")).containsExactly("Städtle");
    }

    @Test
    void aFailedImportLeavesTheOldDictionary() throws IOException {
        importDictionary.importFrom(SAMPLE);
        List<Map<String, Object>> before = everything();
        Path brokenAtTheEnd = Files.writeString(dir.resolve("broken.jsonl"), record("Hund", "dog") + "\n{oops\n");
        Path withoutGerman = Files.writeString(dir.resolve("english.jsonl"),
                record("hand", "part of the arm").replace("\"de\"", "\"en\""));

        assertThatThrownBy(() -> importDictionary.importFrom(brokenAtTheEnd)).hasMessageContaining("line 2");
        assertThatThrownBy(() -> importDictionary.importFrom(withoutGerman)).hasMessageContaining("no German words");

        assertThat(everything()).isEqualTo(before);
    }

    // --- helpers ---

    private List<String> lemmasFor(String word) {
        return jdbc.queryForList("""
                SELECT DISTINCT e.lemma FROM dictionary.dictionary_form f
                JOIN dictionary.dictionary_entry e ON e.id = f.entry_id
                WHERE lower(f.form) = lower(?) ORDER BY e.lemma
                """, String.class, word);
    }

    private List<String> gendersFor(String noun) {
        return jdbc.queryForList("""
                SELECT e.gender FROM dictionary.dictionary_form f
                JOIN dictionary.dictionary_entry e ON e.id = f.entry_id WHERE f.form = ?
                """, String.class, noun);
    }

    private List<Map<String, Object>> everything() {
        return jdbc.queryForList("""
                SELECT e.id, e.lemma, e.part_of_speech, e.gender, e.meanings::text, f.form, f.tags::text
                FROM dictionary.dictionary_entry e LEFT JOIN dictionary.dictionary_form f ON f.entry_id = e.id
                ORDER BY e.id, f.form
                """);
    }

    private UUID idOf(String lemma) {
        return jdbc.queryForObject("SELECT id FROM dictionary.dictionary_entry WHERE lemma = ?", UUID.class, lemma);
    }

    private List<String> meaningsOf(UUID id) {
        return jdbc.queryForList(
                "SELECT unnest(meanings) FROM dictionary.dictionary_entry WHERE id = ?", String.class, id);
    }

    private Path file(String word, String meaning) throws IOException {
        return Files.writeString(dir.resolve(meaning + ".jsonl"), record(word, meaning) + "\n");
    }

    private static String record(String word, String meaning) {
        return """
                {"word":"%1$s","pos":"noun","lang_code":"de","head_templates":[{"expansion":"%1$s m (strong)"}],\
                "senses":[{"glosses":["%2$s"]}]}""".formatted(word, meaning);
    }
}
