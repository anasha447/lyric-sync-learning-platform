package de.anashabib.lyricsync.catalog.domain.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static de.anashabib.lyricsync.catalog.domain.model.TestSongs.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SongLyricsTest {

    private static final SongLine CHORUS = stored(0, "Refrain", "Chorus");
    private static final SongLine VERSE = stored(1, "Alte Strophe", "Old verse");
    private static final SongLine CHORUS_AGAIN = stored(2, "Refrain", "Chorus, again");

    private final Song song = TestSongs.saved(TestSongs.draft(UUID.randomUUID(), List.of(CHORUS, VERSE, CHORUS_AGAIN)))
            .submitForAnalysis(TestSongs.RUN);

    @Test
    void aLineWhoseTextStaysKeepsItsIdAndTranslationAtItsNewPlace() {
        List<SongLine> lines = song.withLyrics(List.of(line(0, 500, 900, "Neuer Anfang"), line(1, 1_100, 1_900, "Refrain"),
                line(2, 2_100, 2_900, "Neue Strophe"), line(3, 3_100, 3_900, "Refrain"))).lines();

        assertThat(lines).extracting(SongLine::id).containsExactly(null, CHORUS.id(), null, CHORUS_AGAIN.id());
        assertThat(lines).extracting(SongLine::contextualTranslation).containsExactly(null, "Chorus", null, "Chorus, again");
        assertThat(lines).extracting(SongLine::startMs).containsExactly(500, 1_100, 2_100, 3_100);
        assertThat(lines).extracting(SongLine::lineIndex).containsExactly(0, 1, 2, 3);
    }

    @Test
    void oneMoreRepetitionIsANewLine() {
        List<SongLine> lines = song.withLyrics(List.of(line(0, 1_000, 1_900, "Refrain"), line(1, 2_000, 2_900, "Refrain"),
                line(2, 3_000, 3_900, "Refrain"))).lines();

        assertThat(lines).extracting(SongLine::id).containsExactly(CHORUS.id(), CHORUS_AGAIN.id(), null);
    }

    @Test
    void newLyricsNeedANewAnalysis() {
        Song reviewed = song.analysisSucceeded();

        assertThatThrownBy(() -> reviewed.withLyrics(List.of(line(0, 0, 900, "Neu")))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void anInstrumentalLineHasNoTranslation() {
        SongLine silent = new SongLine(UUID.randomUUID(), 0, "", 0, 900, true, null, null);
        Song instrumental = TestSongs.draft(UUID.randomUUID(), List.of(silent));

        assertThatThrownBy(() -> instrumental.withTranslation(silent.id(), "la la")).isInstanceOf(IllegalStateException.class);
    }

    private static SongLine stored(int index, String text, String translation) {
        return new SongLine(UUID.randomUUID(), index, text, 1_000 * (index + 1), 1_000 * (index + 1) + 900, false, translation, null);
    }
}
