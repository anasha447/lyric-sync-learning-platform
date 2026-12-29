package de.anashabib.lyricsync.catalog.domain.model;

import de.anashabib.lyricsync.catalog.domain.model.enums.MatchStatus;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TokenTest {

    private final UUID entry = UUID.randomUUID();

    @Test
    void theEntryReplacesTheGuessedLemmaAndGender() {
        Token token = new Token(0, "Röslein", 0, 7, "Rösleinen", "NOUN", Map.of("Gender", "Fem", "Case", "Nom"),
                null, null, null);
        assertThat(token.matchStatus()).isEqualTo(MatchStatus.UNMATCHED);

        Token linked = token.linkedTo(entry, "Rose", "Neut");

        assertThat(linked.matchStatus()).isEqualTo(MatchStatus.MATCHED);
        assertThat(linked.dictionaryEntryId()).isEqualTo(entry);
        assertThat(linked.lemma()).isEqualTo("Rose");
        assertThat(linked.morph()).containsOnly(Map.entry("Gender", "Neut"), Map.entry("Case", "Nom"));
    }

    @Test
    void anEntryWithoutGenderKeepsWhatTheAnalysisFound() {
        Token token = new Token(0, "der", 0, 3, "der", "DET", Map.of("Gender", "Masc"), null, null, null);
        assertThat(token.linkedTo(entry, "der", null).morph()).containsEntry("Gender", "Masc");
    }

    @Test
    void halfASplitVerbKeepsItsOwnLemma() {
        Token token = new Token(1, "lachst", 3, 9, "lachen", "VERB", Map.of(), 3, "auslachsten", null)
                .linkedTo(entry, "auslachen", null);
        assertThat(token.lemma()).isEqualTo("lachen");
        assertThat(token.separableLemma()).isEqualTo("auslachen");
        assertThat(token.withoutPartner().partnerIndex()).isNull();
    }
}
