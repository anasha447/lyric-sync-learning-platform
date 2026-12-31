package de.anashabib.lyricsync.catalog.adapter.out.dictionary;

import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.Token;
import de.anashabib.lyricsync.dictionary.LinkedWord;
import de.anashabib.lyricsync.dictionary.WordToLink;
import de.anashabib.lyricsync.dictionary.WordToLink.SplitVerb;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DictionaryAdapterTest {

    private final LinkedWord anrufen = new LinkedWord(UUID.randomUUID(), "anrufen", null);
    private final List<WordToLink> asked = new ArrayList<>();

    @Test
    void asksInTheDictionarysTermsAndKeepsAnswersWithTheirWords() {
        LinkedWord haus = new LinkedWord(UUID.randomUUID(), "Haus", "NEUTER");
        SongAnalysis linked = link(new SongAnalysis(UUID.randomUUID(), UUID.randomUUID(), Map.of(
                4, List.of(new Token(0, "Häuser", 0, 6, "Häus", "NOUN", Map.of("Gender", "Masc"), null, null, null)),
                1, List.of(half(0, "Ruf", 1), half(1, "an", 0)))),
                Optional.of(anrufen), Optional.of(anrufen), Optional.of(haus));

        SplitVerb split = new SplitVerb("anrufen", "Ruf", "an");
        assertThat(asked).containsExactly(
                new WordToLink("Ruf", "Ruf", "VERB", null, true, split),
                new WordToLink("an", "an", "VERB", null, false, split),
                new WordToLink("Häuser", "Häus", "NOUN", "MASCULINE", true, null));
        Token house = linked.tokensByLine().get(4).getFirst();
        assertThat(house.lemma()).isEqualTo("Haus");
        assertThat(house.morph()).containsEntry("Gender", "Neut");
        assertThat(linked.tokensByLine().get(1)).extracting(Token::partnerIndex).containsExactly(1, 0);
        assertThat(linked.tokensByLine().get(1)).extracting(Token::dictionaryEntryId).containsOnly(anrufen.entryId());
    }

    @Test
    void halvesWithDifferentEntriesAreNoLongerPartners() {
        SongAnalysis linked = link(new SongAnalysis(UUID.randomUUID(), UUID.randomUUID(), Map.of(0, List.of(half(0, "ist", 1), half(1, "still", 0)))),
                Optional.of(new LinkedWord(UUID.randomUUID(), "sein", null)), Optional.empty());

        assertThat(linked.tokensByLine().get(0)).allSatisfy(token -> {
            assertThat(token.partnerIndex()).isNull();
            assertThat(token.separableLemma()).isNull();
        });
        assertThat(linked.tokensByLine().get(0).getFirst().lemma()).isEqualTo("sein");
    }

    @SafeVarargs
    private SongAnalysis link(SongAnalysis analysis, Optional<LinkedWord>... answers) {
        return new DictionaryAdapter(words -> {
            asked.addAll(words);
            return List.of(answers);
        }, entryIds -> Map.of(), null).link(analysis);
    }

    private static Token half(int index, String text, int partner) {
        return new Token(index, text, 0, text.length(), text, "VERB", Map.of(), partner, "anrufen", null);
    }
}
