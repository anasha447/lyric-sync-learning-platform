package de.anashabib.lyricsync.learning;
import com.jayway.jsonpath.JsonPath;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.catalog.PublishedLines;
import de.anashabib.lyricsync.dictionary.WordMeanings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static de.anashabib.lyricsync.TestLogin.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A word from the song to the learner's list, with a real Postgres. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SavedWordsApiTest {

    private static final String VOCAB = "/api/vocab";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean WordMeanings meanings;
    @MockitoSpyBean PublishedLines lines;

    private final UUID anna = UUID.randomUUID();
    private UUID tree;
    private UUID song;
    private UUID firstLine;
    private UUID secondLine;
    private UUID treeInFirstLine;

    @BeforeEach
    void aSongWithATree() {
        tree = entry("Baum", "NOUN", "MASCULINE", "tree");
        song = song("PUBLISHED");
        firstLine = line(song, 0, "Der Baum ist alt", "The tree is old");
        secondLine = line(song, 1, "Am Baum", "By the tree");
        treeInFirstLine = token(firstLine, 1, "Baum", tree);
    }

    @Test
    void aWordIsSavedWithTheLineItWasHeardIn() throws Exception {
        save(anna, treeInFirstLine).andExpect(status().isCreated())
                .andExpect(jsonPath("$.outcome").value("SAVED"))
                .andExpect(jsonPath("$.word.lemma").value("Baum"));

        list(anna).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").isNotEmpty())
                .andExpect(jsonPath("$.items[0].lemma").value("Baum"))
                .andExpect(jsonPath("$.items[0].partOfSpeech").value("NOUN"))
                .andExpect(jsonPath("$.items[0].gender").value("MASCULINE"))
                .andExpect(jsonPath("$.items[0].meanings[0]").value("tree"))
                .andExpect(jsonPath("$.items[0].sightings").value(1))
                .andExpect(jsonPath("$.items[0].savedAt").isNotEmpty())
                .andExpect(jsonPath("$.items[0].heardIn.songSlug").value("test-" + song))
                .andExpect(jsonPath("$.items[0].heardIn.text").value("Der Baum ist alt"))
                .andExpect(jsonPath("$.items[0].heardIn.translation").value("The tree is old"))
                .andExpect(jsonPath("$.items[0].heardIn.audioUrl").value(endsWith("/audio/" + song + ".mp3")))
                .andExpect(jsonPath("$.items[0].heardIn.startMs").value(0))
                .andExpect(jsonPath("$.items[0].heardIn.endMs").value(1500))
                .andExpect(jsonPath("$.items[0].heardIn.words[0].start").value(5))
                .andExpect(jsonPath("$.items[0].heardIn.words[0].end").value(9));
    }

    @Test
    void theFormsAreTheSameAsOnTheSongPage() throws Exception {
        UUID go = entry("gehen", "VERB", null, "to go");
        jdbc.update("UPDATE dictionary.dictionary_entry SET plural = 'die Bäume' WHERE id = ?", tree);
        jdbc.update("""
                UPDATE dictionary.dictionary_entry
                SET present_tense = 'er geht', past_tense = 'er ging', perfect_tense = 'er ist gegangen' WHERE id = ?
                """, go);

        save(anna, treeInFirstLine).andExpect(jsonPath("$.word.plural").value("die Bäume"))
                .andExpect(jsonPath("$.word.present").isEmpty());
        save(anna, token(secondLine, 0, "Geh", go));

        list(anna).andExpect(jsonPath("$.items[0].present").value("er geht"))
                .andExpect(jsonPath("$.items[0].past").value("er ging"))
                .andExpect(jsonPath("$.items[0].perfect").value("er ist gegangen"))
                .andExpect(jsonPath("$.items[0].plural").isEmpty())
                .andExpect(jsonPath("$.items[1].plural").value("die Bäume"));
    }

    @Test
    void anotherLineIsAddedAndTheSameLineCountsOnce() throws Exception {
        save(anna, treeInFirstLine);
        save(anna, treeInFirstLine).andExpect(status().isOk()).andExpect(jsonPath("$.outcome").value("ALREADY_SAVED"));
        save(anna, token(firstLine, 3, "Baum", tree)).andExpect(jsonPath("$.outcome").value("ALREADY_SAVED"));
        save(anna, token(secondLine, 1, "Baum", tree)).andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("LINE_ADDED"))
                .andExpect(jsonPath("$.word.sightings").value(2));

        list(anna).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].heardIn.text").value("Am Baum")); // the newest one
    }

    @Test
    void aNewAnalysisOfTheSongChangesNothing() throws Exception {
        save(anna, treeInFirstLine);
        jdbc.update("DELETE FROM catalog.token WHERE line_id = ?", firstLine);
        UUID sameWordAfterwards = token(firstLine, 1, "Baum", tree);

        list(anna).andExpect(jsonPath("$.items[0].heardIn.text").value("Der Baum ist alt"));
        save(anna, sameWordAfterwards).andExpect(jsonPath("$.outcome").value("ALREADY_SAVED"));
        save(anna, treeInFirstLine).andExpect(status().isNotFound());
    }

    @Test
    void anUnpublishedSongIsHiddenButTheWordStays() throws Exception {
        save(anna, treeInFirstLine);
        UUID other = song("PUBLISHED");
        save(anna, token(line(other, 0, "Kein Baum", null), 1, "Baum", tree));

        setStatus(other, "READY_FOR_REVIEW");
        list(anna).andExpect(jsonPath("$.items[0].sightings").value(2))
                .andExpect(jsonPath("$.items[0].heardIn.text").value("Der Baum ist alt")); // the newest one that may be shown

        setStatus(song, "READY_FOR_REVIEW");
        list(anna).andExpect(jsonPath("$.items[0].lemma").value("Baum")).andExpect(jsonPath("$.items[0].heardIn").isEmpty());
    }

    @Test
    void onlyWordsFromTheLibraryThatHaveAnEntryCanBeSaved() throws Exception {
        UUID hidden = token(line(song("READY_FOR_REVIEW"), 0, "Ein Baum", null), 1, "Baum", tree);
        save(anna, hidden).andExpect(status().isNotFound());
        save(anna, UUID.randomUUID()).andExpect(status().isNotFound());
        save(anna, token(firstLine, 2, "ist", null)).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Word without an entry"));
        send(anna, "{}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("tokenId"));
        send(anna, "{\"tokenId\": \"no id\"}").andExpect(status().isBadRequest());

        list(anna).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void nobodyReachesSomebodyElsesWords() throws Exception {
        String saved = JsonPath.read(save(anna, treeInFirstLine).andReturn().getResponse().getContentAsString(), "$.word.id");
        UUID ben = UUID.randomUUID();

        list(ben).andExpect(jsonPath("$.totalItems").value(0));
        mockMvc.perform(delete(VOCAB + "/" + saved).with(as(ben, "MEMBER"))).andExpect(status().isNotFound());
        save(ben, treeInFirstLine).andExpect(status().isCreated()); // his own one
        list(anna).andExpect(jsonPath("$.totalItems").value(1)).andExpect(jsonPath("$.items[0].id").value(saved));

        mockMvc.perform(get(VOCAB)).andExpect(status().isUnauthorized());
    }

    @Test
    void aRemovedWordIsGoneWithItsLinesAndCanBeSavedAgain() throws Exception {
        String saved = JsonPath.read(save(anna, treeInFirstLine).andReturn().getResponse().getContentAsString(), "$.word.id");

        mockMvc.perform(delete(VOCAB + "/" + saved).with(as(anna, "MEMBER"))).andExpect(status().isNoContent());
        mockMvc.perform(delete(VOCAB + "/" + saved).with(as(anna, "MEMBER"))).andExpect(status().isNotFound());

        list(anna).andExpect(jsonPath("$.totalItems").value(0));
        save(anna, treeInFirstLine).andExpect(status().isCreated()).andExpect(jsonPath("$.word.sightings").value(1));
    }

    @Test
    void aDoubleClickSavesOnce() throws Exception {
        Callable<Integer> click = () -> save(anna, treeInFirstLine).andReturn().getResponse().getStatus();
        try (var threads = Executors.newFixedThreadPool(6)) {
            var answers = threads.invokeAll(Collections.nCopies(12, click)).stream().map(answer -> answer.resultNow()).toList();
            assertThat(answers).containsOnly(200, 201).containsOnlyOnce(201);
        }

        list(anna).andExpect(jsonPath("$.totalItems").value(1)).andExpect(jsonPath("$.items[0].sightings").value(1));
    }

    @Test
    void aLongListNeedsAsManyQueriesAsAShortOne() throws Exception {
        save(anna, treeInFirstLine);
        save(anna, token(secondLine, 0, "Am", entry("an", "PREPOSITION", null, "at")));
        save(anna, token(secondLine, 2, "alt", entry("alt", "ADJECTIVE", null, "old")));
        clearInvocations(meanings, lines);

        list(anna).andExpect(jsonPath("$.totalItems").value(3)).andExpect(jsonPath("$.items[0].lemma").value("alt")); // newest first

        verify(meanings, times(1)).of(any());
        verify(lines, times(1)).clips(any());

        clearInvocations(meanings, lines);
        find(anna, "?sort=oldest").andExpect(jsonPath("$.items[0].lemma").value("Baum"));
        verify(meanings, times(1)).of(any());
        verify(lines, times(1)).clips(any());
    }

    @Test
    void theListCanBeSearchedFilteredAndSorted() throws Exception {
        save(anna, treeInFirstLine);
        save(anna, token(secondLine, 1, "Baum", tree));
        save(anna, token(secondLine, 2, "Tür", entry("Tür", "NOUN", "FEMININE", "door")));
        save(anna, token(secondLine, 3, "gehen", entry("gehen", "VERB", null, "to go")));
        save(anna, token(secondLine, 4, "alt", entry("alt", "ADJECTIVE", null, "old")));

        found(anna, "?q=tuer", "Tür");
        found(anna, "?q=tre", "Baum");
        found(anna, "?kind=der", "Baum");
        found(anna, "?kind=verb", "gehen");
        found(anna, "?kind=other", "alt");
        found(anna, "?kind=das");
        found(anna, "?q=o&kind=die", "Tür");
        found(anna, "?sort=oldest", "Baum", "Tür", "gehen", "alt");
        found(anna, "?sort=most-heard", "Baum", "alt", "gehen", "Tür");
        found(UUID.randomUUID(), "?q=baum");
    }

    @Test
    void aFoundListHasPagesToo() throws Exception {
        for (int i = 0; i < 21; i++) {
            save(anna, token(firstLine, 10 + i, "Wort" + i, entry("Wort" + i, "NOUN", "NEUTER", "word")));
        }

        find(anna, "?q=word").andExpect(jsonPath("$.totalItems").value(21)).andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items.length()").value(20));
        find(anna, "?q=word&page=1").andExpect(jsonPath("$.items.length()").value(1)).andExpect(jsonPath("$.items[0].lemma").value("Wort0"));
    }

    @Test
    void anUnknownChoiceIsRefused() throws Exception {
        find(anna, "?kind=noun").andExpect(status().isBadRequest());
        find(anna, "?sort=a-z").andExpect(status().isBadRequest());
        find(anna, "?q=" + "a".repeat(81)).andExpect(status().isBadRequest());
    }

    private void found(UUID account, String query, String... lemmas) throws Exception {
        find(account, query).andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(lemmas.length))
                .andExpect(jsonPath("$.items[*].lemma").value(equalTo(List.of(lemmas))));
    }

    private ResultActions find(UUID account, String query) throws Exception {
        return mockMvc.perform(get(VOCAB + query).with(as(account, "MEMBER")));
    }

    private ResultActions save(UUID account, UUID token) throws Exception {
        return send(account, "{\"tokenId\": \"" + token + "\"}");
    }

    private ResultActions send(UUID account, String json) throws Exception {
        return mockMvc.perform(post(VOCAB).contentType(MediaType.APPLICATION_JSON).content(json).with(as(account, "MEMBER")));
    }

    private ResultActions list(UUID account) throws Exception {
        return mockMvc.perform(get(VOCAB).with(as(account, "MEMBER")));
    }

    /** The same word can be there from another test: an entry is unique by its lemma, type and gender. */
    private UUID entry(String lemma, String type, String gender, String meaning) {
        return jdbc.queryForObject("""
                INSERT INTO dictionary.dictionary_entry (lemma, part_of_speech, gender, meanings, source)
                VALUES (?, ?, ?, ARRAY[?], 'manual')
                ON CONFLICT ON CONSTRAINT dictionary_entry_identity DO UPDATE SET meanings = excluded.meanings
                RETURNING id
                """, UUID.class, lemma, type, gender, meaning);
    }

    private UUID song(String status) {
        UUID artist = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO catalog.artist (id, name) VALUES (?, ?)", artist, "Testchor " + artist);
        jdbc.update("""
                INSERT INTO catalog.song (id, slug, title, artist_id, language_code, cefr_level, duration_ms, status, license_type, license_note, audio_key, published_at)
                VALUES (?, ?, 'Test', ?, 'de', 'A1', 8000, ?, 'own_recording', 'Silence.', ?, CASE WHEN ? = 'PUBLISHED' THEN now() END)
                """, id, "test-" + id, artist, status, "audio/" + id + ".mp3", status);
        return id;
    }

    private void setStatus(UUID songId, String status) {
        jdbc.update("UPDATE catalog.song SET status = ?, published_at = NULL WHERE id = ?", status, songId);
    }

    private UUID line(UUID songId, int index, String text, String translation) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO catalog.song_line (id, song_id, line_index, raw_text, start_ms, end_ms, contextual_translation)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, id, songId, index, text, index * 2000, index * 2000 + 1500, translation);
        return id;
    }

    private UUID token(UUID lineId, int index, String surface, UUID entryId) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO catalog.token (id, line_id, token_index, surface, lemma, part_of_speech, morph, char_start, char_end, dictionary_entry_id, match_status)
                VALUES (?, ?, ?, ?, ?, 'X', '{}', ?, ?, ?, ?)
                """, id, lineId, index, surface, surface, index * 5, index * 5 + surface.length(), entryId, entryId == null ? "UNMATCHED" : "MATCHED");
        return id;
    }
}
