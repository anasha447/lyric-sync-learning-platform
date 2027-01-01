package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedSong;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedToken;
import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.CategoryRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.DictionaryPort;
import de.anashabib.lyricsync.catalog.application.port.out.DictionaryPort.Entry;
import de.anashabib.lyricsync.catalog.application.port.out.PublishedSongQueryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort.StoredToken;
import de.anashabib.lyricsync.catalog.domain.model.KeyForms;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.TestSongs;
import de.anashabib.lyricsync.catalog.domain.model.Token;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class BrowseSongsServiceTest {

    private static final UUID DER = UUID.randomUUID();
    private static final UUID SEE = UUID.randomUUID();

    private final PublishedSongQueryPort query = mock();
    private final TokenRepositoryPort tokens = mock();
    private final DictionaryPort dictionary = mock();
    private final BrowseSongsService service = new BrowseSongsService(query, tokens, mock(CaseRepositoryPort.class), dictionary,
            mock(CategoryRepositoryPort.class), mock(SongRanking.class));

    private final Song song = TestSongs.saved(TestSongs.published(UUID.randomUUID(), "Der See", CefrLevel.A1));

    @Test
    void everyWordComesWithItsWordTypeGenderAndMeanings() {
        sung(Map.of(
                0, List.of(token(0, "Der", "DET", "Masc", DER), token(1, "See", "NOUN", "Masc", SEE)),
                1, List.of(token(0, "See", "NOUN", "Masc", SEE))));
        when(dictionary.entries(Set.of(DER, SEE))).thenReturn(Map.of(
                DER, new Entry("DETERMINER", List.of("the"), KeyForms.NONE),
                SEE, new Entry("NOUN", List.of("lake"), new KeyForms("die Seen", null, null, null))));

        PublishedSong found = service.findPublished(song.slug()).orElseThrow();

        assertThat(found.tokensOf(0)).extracting(PublishedToken::partOfSpeech).containsExactly("DETERMINER", "NOUN");
        assertThat(found.tokensOf(0)).extracting(PublishedToken::gender)
                .as("only a noun has a gender of its own").containsExactly(null, "MASCULINE");
        assertThat(found.tokensOf(1)).extracting(PublishedToken::meanings).containsExactly(List.of("lake"));
        assertThat(found.tokensOf(1)).extracting(word -> word.forms().plural()).containsExactly("die Seen");
        // the whole song in one question to each, however many words it has
        verify(tokens).findBySong(song.id());
        verify(dictionary).entries(Set.of(DER, SEE));
        verifyNoMoreInteractions(tokens, dictionary);
    }

    @Test
    void theEntryDecidesWhetherAWordIsANoun() {
        sung(Map.of(0, List.of(token(0, "Muss", "NOUN", "Neut", DER))));
        when(dictionary.entries(Set.of(DER))).thenReturn(Map.of(DER, new Entry("VERB", List.of("must"), KeyForms.NONE)));

        PublishedToken word = service.findPublished(song.slug()).orElseThrow().tokensOf(0).getFirst();

        assertThat(word.partOfSpeech()).isEqualTo("VERB");
        assertThat(word.gender()).isNull();
    }

    @Test
    void anUnmatchedWordHasNoWordTypeOrMeanings() {
        sung(Map.of(0, List.of(token(0, "Annabell", "PROPN", "Fem", null), token(1, "la", "X", null, null))));
        when(dictionary.entries(Set.of())).thenReturn(Map.of());

        List<PublishedToken> words = service.findPublished(song.slug()).orElseThrow().tokensOf(0);

        assertThat(words).allSatisfy(word -> {
            assertThat(word.partOfSpeech()).isNull();
            assertThat(word.meanings()).isEmpty();
        });
        assertThat(words).extracting(PublishedToken::gender)
                .as("without an entry, the analysis's gender is the best there is").containsExactly("FEMININE", null);
    }

    @Test
    void aSongWithoutTokensStillPlays() {
        sung(Map.of());
        when(dictionary.entries(Set.of())).thenReturn(Map.of());

        assertThat(service.findPublished(song.slug()).orElseThrow().tokensOf(0)).isEmpty();
    }

    private void sung(Map<Integer, List<StoredToken>> byLine) {
        when(query.findPublishedBySlug(song.slug())).thenReturn(Optional.of(new PublishedSong(song, "Traditional")));
        when(tokens.findBySong(song.id())).thenReturn(byLine);
    }

    private static StoredToken token(int index, String surface, String tag, String gender, UUID entry) {
        return new StoredToken(UUID.randomUUID(), null, new Token(index, surface, index * 10, index * 10 + surface.length(),
                surface, tag, gender == null ? Map.of() : Map.of("Gender", gender), null, null, entry));
    }
}
