package de.anashabib.lyricsync.dictionary;

import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.dictionary.WordToLink.SplitVerb;
import de.anashabib.lyricsync.dictionary.application.port.in.ImportDictionaryUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** From a word in a line to its entry, with real Wiktionary records in a real Postgres. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class WordLinkingTest {

    @Autowired WordLinker linker;
    @Autowired ImportDictionaryUseCase importDictionary;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void importTheSample() {
        jdbc.update("DELETE FROM dictionary.dictionary_entry");
        importRecords();
    }

    private void importRecords() {
        importDictionary.importFrom(Path.of("src/test/resources/dictionary/wiktionary-sample.jsonl"));
    }

    @Test
    void wordsLeadToTheirEntries() {
        assertThat(link("ging", "gehen", "VERB", null)).isEqualTo("gehen null");
        assertThat(link("SCHÖNSTEN", "SCHÖNSTEN", "ADJ", null)).as("umlauts ignore case too").isEqualTo("schön null");
        assertThat(link("Häusern", "Haus", "NOUN", null)).isEqualTo("Haus NEUTER");
        assertThat(link("Band", "Band", "NOUN", "FEMININE")).isEqualTo("Band FEMININE");
        assertThat(link("Tore", "Tor", "NOUN", null)).isEqualTo("Tor NEUTER");
        assertThat(link("mich", "sich", "PRON", null)).isEqualTo("ich null");
        assertThat(link("uns", "sich", "PRON", null)).isEqualTo("wir null");
        assertThat(link("Annabell", "Annabell", "PROPN", null)).isEqualTo("unmatched");
    }

    @Test
    void aDiminutiveIsNeuterAlthoughItsNounIsNot() {
        jdbc.update("""
                INSERT INTO dictionary.dictionary_entry (lemma, part_of_speech, gender, meanings, source)
                VALUES ('Blume', 'NOUN', 'FEMININE', ARRAY['flower'], 'manual')""");
        importRecords();
        assertThat(link("Blümlein", "Blümlein", "NOUN", null)).isEqualTo("Blume NEUTER");
    }

    @Test
    void bothHalvesOfASplitVerbLeadToTheWholeVerb() {
        SplitVerb split = new SplitVerb("anrufen", "rufe", "an");
        assertThat(linker.link(List.of(
                new WordToLink("rufe", "rufen", "VERB", null, false, split),
                new WordToLink("an", "an", "ADP", null, false, split))))
                .extracting(link -> link.map(LinkedWord::lemma).orElse("unmatched"))
                .containsExactly("anrufen", "anrufen");
    }

    private String link(String surface, String lemma, String tag, String gender) {
        return linker.link(List.of(new WordToLink(surface, lemma, tag, gender, false, null))).getFirst()
                .map(link -> link.lemma() + " " + link.gender()).orElse("unmatched");
    }
}
