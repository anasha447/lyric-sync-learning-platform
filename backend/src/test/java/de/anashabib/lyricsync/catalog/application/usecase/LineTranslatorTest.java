package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TranslationPort;
import de.anashabib.lyricsync.catalog.application.port.out.exception.TranslationException;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongLine;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static de.anashabib.lyricsync.catalog.domain.model.TestSongs.draft;
import static de.anashabib.lyricsync.catalog.domain.model.TestSongs.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class LineTranslatorTest {

    private final SongRepositoryPort songs = mock();
    private final List<List<String>> sent = new ArrayList<>();
    private String context;

    private final TranslationPort english = (lines, songText) -> {
        sent.add(lines);
        context = songText;
        return lines.stream().map(line -> "EN " + line).toList();
    };

    @Test
    void translatesARepeatedLineOnceAndLeavesInstrumentalLinesAlone() {
        translator(english).translate(song(
                line(0, 1_000, 2_000, "Am Brunnen"), line(1, 2_000, 3_000, ""),
                line(2, 3_000, 4_000, "Da steht"), line(3, 4_000, 5_000, "Am Brunnen")));

        assertThat(sent).containsExactly(List.of("Am Brunnen", "Da steht"));
        assertThat(context).isEqualTo("Am Brunnen\nDa steht\nAm Brunnen");
        assertThat(saved().lines()).extracting(SongLine::rawText, SongLine::contextualTranslation).containsExactly(
                tuple("Am Brunnen", "EN Am Brunnen"), tuple("", null),
                tuple("Da steht", "EN Da steht"), tuple("Am Brunnen", "EN Am Brunnen"));
    }

    @Test
    void keepsATranslationThatIsThereAlready() {
        SongLine edited = line(0, 1_000, 2_000, "Am Brunnen").withTranslation("By the well, edited by hand");

        translator(english).translate(song(edited, line(1, 2_000, 3_000, "Da steht")));

        assertThat(sent).containsExactly(List.of("Da steht"));
        assertThat(saved().lines()).extracting(SongLine::contextualTranslation)
                .containsExactly("By the well, edited by hand", "EN Da steht");
    }

    @Test
    void asksForNothingWhenEveryLineIsTranslated() {
        translator(english).translate(song(line(0, 1_000, 2_000, "Da steht").withTranslation("There stands")));

        assertThat(sent).isEmpty();
        verify(songs, never()).save(any());
    }

    @Test
    void aSongGoesOnWithoutTranslationsWhenTheServiceCantHelp() {
        TranslationPort broken = (lines, songText) -> {
            throw new TranslationException("The characters are used up");
        };

        assertThatCode(() -> translator(broken).translate(song(line(0, 1_000, 2_000, "Da steht"))))
                .doesNotThrowAnyException();
        verify(songs, never()).save(any());
    }

    private LineTranslator translator(TranslationPort port) {
        return new LineTranslator(songs, port);
    }

    private static Song song(SongLine... lines) {
        return draft(UUID.randomUUID(), List.of(lines));
    }

    private Song saved() {
        ArgumentCaptor<Song> song = ArgumentCaptor.captor();
        verify(songs).save(song.capture());
        return song.getValue();
    }
}
