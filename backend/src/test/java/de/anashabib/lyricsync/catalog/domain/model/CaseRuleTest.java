package de.anashabib.lyricsync.catalog.domain.model;

import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort.StoredCase;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseDecision;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseRule;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CaseRuleTest {

    private static final CaseGroup GROUP =
            new CaseGroup(4, 23, "durch diese Straßen", GrammarCase.AKKUSATIV, CaseRule.PREPOSITION, "durch");

    @ParameterizedTest
    @CsvSource({"FORM, dem Licht, dem, dem = Dativ", "PREPOSITION, mit dir, mit, mit + Dativ", "JOINED_PREPOSITION, im Regen, im, im = Dativ",
            "TWO_WAY_PREPOSITION, auf dem Dach, dem, auf dem = Dativ", "VERB, uns, gehören, gehören + Dativ"})
    void theReasonIsOneShortLine(CaseRule rule, String words, String decidedBy, String reason) {
        assertThat(new CaseGroup(0, words.length(), words, GrammarCase.DATIV, rule, decidedBy).explanation()).isEqualTo(reason);
    }

    @Test
    void learnersSeeNothingUntilAnAdminDecides() {
        assertThat(stored(null).confirmed()).isNull();
        assertThat(stored(CaseDecision.NONE).confirmed()).isNull();
        assertThat(stored(CaseDecision.AKKUSATIV).confirmed()).isEqualTo(GrammarCase.AKKUSATIV);
    }

    @Test
    void theRulesReasonIsGoneWhenTheAdminDisagrees() {
        assertThat(stored(CaseDecision.AKKUSATIV).explanation()).isEqualTo("durch + Akkusativ");
        assertThat(stored(CaseDecision.DATIV).confirmed()).isEqualTo(GrammarCase.DATIV);
        assertThat(stored(CaseDecision.DATIV).explanation()).isNull();
    }

    private static StoredCase stored(CaseDecision decision) {
        return new StoredCase(UUID.randomUUID(), GROUP, decision);
    }
}
