package de.anashabib.lyricsync.dictionary.domain.model;

import de.anashabib.lyricsync.dictionary.domain.model.enums.Auxiliary;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class KeyFormsTest {

    @Test
    void sichStandsBeforeASplitPrefix() {
        KeyForms anmelden = KeyForms.ofVerb(false, true, "meldet an", "meldete an", "angemeldet", Set.of(Auxiliary.HABEN));

        assertThat(anmelden).isEqualTo(new KeyForms(null, "er meldet sich an", "er meldete sich an", "er hat sich angemeldet"));
    }

    @Test
    void anImpersonalVerbHasEs() {
        assertThat(KeyForms.ofVerb(true, true, "ereignet", "ereignete", "ereignet", Set.of(Auxiliary.HABEN)))
                .isEqualTo(new KeyForms(null, "es ereignet sich", "es ereignete sich", "es hat sich ereignet"));
    }

    @Test
    void whatIsMissingStaysMissing() {
        assertThat(KeyForms.ofVerb(false, false, "geht", null, "gegangen", Set.of()))
                .isEqualTo(new KeyForms(null, "er geht", null, null));
        assertThat(KeyForms.ofNoun(null)).isEqualTo(KeyForms.NONE);
    }
}
