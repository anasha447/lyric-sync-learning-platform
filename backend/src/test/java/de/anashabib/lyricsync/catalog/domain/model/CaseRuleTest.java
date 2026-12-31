package de.anashabib.lyricsync.catalog.domain.model;

import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort.StoredCase;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseDecision;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseRule;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CaseRuleTest {

    private static final CaseGroup GROUP =
            new CaseGroup(4, 23, "durch diese Straßen", GrammarCase.AKKUSATIV, CaseRule.PREPOSITION, "durch");

    @ParameterizedTest
    @EnumSource(CaseRule.class)
    void everyExplanationNamesTheWordAndTheCase(CaseRule rule) {
        assertThat(rule.explain("dem", GrammarCase.DATIV)).contains("“dem”", "Dativ").doesNotContain("%");
    }

    @Test
    void learnersSeeNothingUntilAnAdminDecides() {
        assertThat(stored(null).confirmed()).isNull();
        assertThat(stored(CaseDecision.NONE).confirmed()).isNull();
        assertThat(stored(CaseDecision.AKKUSATIV).confirmed()).isEqualTo(GrammarCase.AKKUSATIV);
    }

    @Test
    void theRulesReasonIsGoneWhenTheAdminDisagrees() {
        assertThat(stored(CaseDecision.AKKUSATIV).explanation()).isEqualTo("“durch” always takes Akkusativ.");
        assertThat(stored(CaseDecision.DATIV).confirmed()).isEqualTo(GrammarCase.DATIV);
        assertThat(stored(CaseDecision.DATIV).explanation()).isNull();
    }

    private static StoredCase stored(CaseDecision decision) {
        return new StoredCase(UUID.randomUUID(), GROUP, decision);
    }
}
