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

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static de.anashabib.lyricsync.TestLogin.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Words that come back: from a played song or a saved word to the answer, with a real Postgres. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ReviewsApiTest {

    private static final String REVIEWS = "/api/reviews/";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean WordMeanings meanings;
    @MockitoSpyBean PublishedLines lines;

    private final UUID anna = UUID.randomUUID();
    private UUID song;
    private UUID firstLine;
    private UUID secondLine;
    private UUID lost;

    /** "lost" three times, w2 twice, w3 to w7 once; "ist" twice, which nobody needs a card for. */
    @BeforeEach
    void aSongWithSevenWords() {
        song = song("PUBLISHED");
        firstLine = line(song, 0, "erste Zeile", "first line");
        secondLine = line(song, 1, "zweite Zeile", null);
        token(firstLine, 0, "VERB", word("w2"));
        lost = token(firstLine, 1, "NOUN", word("lost"));
        for (int i = 3; i <= 7; i++) {
            token(firstLine, i, "ADJ", word("w" + i));
        }
        token(firstLine, 8, "AUX", word("ist"));
        token(secondLine, 0, "AUX", word("ist"));
        token(secondLine, 1, "NOUN", word("lost"));
        token(secondLine, 2, "NOUN", word("lost"));
        token(secondLine, 3, "VERB", word("w2"));
    }

    @Test
    void aPlayedSongBringsFiveWordsHoweverOftenItIsPlayed() throws Exception {
        due(anna).andExpect(jsonPath("$.due").value(0)).andExpect(jsonPath("$.more").value(false));
        play(anna, song);
        play(anna, song);
        finish(anna, song);

        due(anna).andExpect(jsonPath("$.due").value(3)).andExpect(jsonPath("$.cards[?(@.saved == true)]").isEmpty())
                .andExpect(jsonPath("$.cards[?(@.lemma == 'ist')]").isEmpty());
        gaps(anna).andExpect(jsonPath("$.due").value(2)).andExpect(jsonPath("$.more").value(false));
    }

    @Test
    void manySongsBringNoMoreThanFiveWordsADayFromAllOfThem() throws Exception {
        for (int i = 0; i < 4; i++) {
            play(anna, songWith("a" + i, "b" + i, "c" + i));
        }

        due(anna).andExpect(jsonPath("$.more").value(true));
        assertThat(waiting(anna)).isEqualTo(5);
        assertThat(jdbc.queryForObject("SELECT count(DISTINCT song_id) FROM learning.review_card WHERE learner_id = ?", Integer.class, anna)).isEqualTo(4);
        daysPass(anna, 1);
        assertThat(waiting(anna)).isEqualTo(10);
    }

    @Test
    void fiveMoreWordsOnRequest() throws Exception {
        play(anna, song);
        play(anna, songWith("more1", "more2", "more3", "more4"));
        assertThat(waiting(anna)).isEqualTo(5);

        more(anna).andExpect(jsonPath("$.due").value(8)).andExpect(jsonPath("$.more").value(false));
        gaps(anna).andExpect(jsonPath("$.due").value(2)); // all five are for the cards
        assertThat(pickedFromOtherSongs(anna)).as("the played songs give their words first").isEqualTo(1);
    }

    @Test
    void withoutAPlayedSongRandomWordsComeOnlyOnRequest() throws Exception {
        due(anna).andExpect(jsonPath("$.due").value(0)).andExpect(jsonPath("$.begun").value(false));

        more(anna).andExpect(jsonPath("$.due").value(5)).andExpect(jsonPath("$.begun").value(true))
                .andExpect(jsonPath("$.cards[?(@.lemma == 'ist')]").isEmpty())
                .andExpect(jsonPath("$.cards[0].line.audioUrl").isNotEmpty());
        due(anna).andExpect(jsonPath("$.due").value(5));
        gaps(anna).andExpect(jsonPath("$.due").value(0));
    }

    @Test
    void randomWordsAreOfTheLearnersLevelAndNeverTheSameTwice() throws Exception {
        UUID fitting = songWith("fit1", "fit2", "fit3", "fit4", "fit5", "fit6");
        jdbc.update("UPDATE catalog.song SET cefr_level = 'B2' WHERE id = ?", fitting);
        mockMvc.perform(patch("/api/me/learner").contentType(MediaType.APPLICATION_JSON).content("{\"level\": \"B2\"}")
                .with(as(anna, "MEMBER"))).andExpect(status().isOk());

        more(anna);
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM learning.review_card c JOIN catalog.song s ON s.id = c.song_id
                WHERE c.learner_id = ? AND s.cefr_level = 'B2'
                """, Integer.class, anna)).isEqualTo(5);
        more(anna).andExpect(jsonPath("$.due").value(10));
    }

    @Test
    void theNumbersInTheMenuDoNotPickWords() throws Exception {
        counts(anna).andExpect(jsonPath("$.cards").value(0)).andExpect(jsonPath("$.gaps").value(0));
        play(anna, song);

        counts(anna).andExpect(jsonPath("$.cards").value(3)).andExpect(jsonPath("$.gaps").value(2));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM learning.review_card WHERE learner_id = ?", Integer.class, anna)).isZero();

        answer(anna, ids(anna).getFirst(), true).andExpect(status().isOk());
        counts(anna).andExpect(jsonPath("$.cards").value(2)).andExpect(jsonPath("$.gaps").value(2));
        mockMvc.perform(get(REVIEWS + "count")).andExpect(status().isUnauthorized());
    }

    @Test
    void onAnotherDayTheSongBringsItsOtherWords() throws Exception {
        play(anna, song);
        assertThat(waiting(anna)).isEqualTo(5);
        daysPass(anna, 1);
        assertThat(waiting(anna)).isEqualTo(5); // opening the review again isn't enough
        play(anna, song);

        assertThat(waiting(anna)).isEqualTo(7);
    }

    @Test
    void aPickedWordThatRestedWaitsForItsSongButASavedOneDoesNot() throws Exception {
        play(anna, song);
        save(anna, lost);
        String saved = card(anna, "lost");
        List<String> ids = ids(anna);
        for (String id : ids) {
            answer(anna, id, true);
        }
        play(anna, song); // too early: the words still rest
        daysPass(anna, 3);
        assertThat(ids(anna)).containsExactly(saved);
        songs(anna).andExpect(jsonPath("$.again.words").value(ids.size() - 1)).andExpect(jsonPath("$.again.song.id").value(song.toString()));
        play(anna, song);

        assertThat(ids(anna)).containsAll(ids);
        songs(anna).andExpect(jsonPath("$.again").isEmpty());
    }

    @Test
    void aMissedWordComesBackWithoutItsSongAndIsAlwaysInTheRound() throws Exception {
        play(anna, song);
        String missed = ids(anna).getLast();
        answer(anna, missed, false);
        daysPass(anna, 1);

        assertThat(ids(anna)).hasSize(3).contains(missed);
        mockMvc.perform(get(REVIEWS + "due?limit=1").with(as(anna, "MEMBER"))).andExpect(jsonPath("$.cards[0].id").value(missed));
    }

    @Test
    void theNextSongIsOneOfTheLevelThatIsNotFinished() throws Exception {
        jdbc.update("UPDATE catalog.song SET status = 'DRAFT', published_at = NULL WHERE id <> ?", song); // other tests leave songs behind
        UUID other = song("PUBLISHED");
        jdbc.update("UPDATE catalog.song SET cefr_level = 'B2' WHERE id = ?", other);
        finish(anna, song);
        songs(anna).andExpect(jsonPath("$.next.song.id").value(other.toString())).andExpect(jsonPath("$.next.finished").value(false));

        jdbc.update("UPDATE learning.learner SET cefr_level = 'A1' WHERE account_id = ?", anna);
        songs(anna).andExpect(jsonPath("$.next.song.id").value(song.toString())).andExpect(jsonPath("$.next.finished").value(true));
        mockMvc.perform(get(REVIEWS + "songs")).andExpect(status().isUnauthorized());
    }

    @Test
    void aCardHasEverythingForBothSides() throws Exception {
        save(anna, lost);

        due(anna).andExpect(jsonPath("$.due").value(1))
                .andExpect(jsonPath("$.cards[0].lemma").value("lost"))
                .andExpect(jsonPath("$.cards[0].meanings[0]").value("meaning"))
                .andExpect(jsonPath("$.cards[0].saved").value(true))
                .andExpect(jsonPath("$.cards[0].daysIfKnown").value(3))
                .andExpect(jsonPath("$.cards[0].line.songSlug").value("test-" + song))
                .andExpect(jsonPath("$.cards[0].line.text").value("erste Zeile"))
                .andExpect(jsonPath("$.cards[0].line.translation").value("first line"))
                .andExpect(jsonPath("$.cards[0].line.startMs").value(0))
                .andExpect(jsonPath("$.cards[0].line.endMs").value(1500))
                .andExpect(jsonPath("$.cards[0].line.audioUrl").value(endsWith("/audio/" + song + ".mp3")))
                .andExpect(jsonPath("$.cards[0].line.words.length()").value(1))
                .andExpect(jsonPath("$.cards[0].line.words[0].start").value(5))
                .andExpect(jsonPath("$.cards[0].line.words[0].end").value(9));
    }

    @Test
    void theMeaningThatFitsTheLineComesFirst() throws Exception {
        save(anna, lost);
        save(anna, tokenOf("w7"));
        jdbc.update("UPDATE dictionary.dictionary_entry SET meanings = ARRAY['a', 'b', 'c', 'line (a note that is far too long to read here)'] WHERE id = ?", word("lost"));

        due(anna).andExpect(jsonPath("$.cards[?(@.lemma == 'lost')].meanings[0]").value("line"));
    }

    @Test
    void aMeaningChosenForTheLineIsOnTheCardAndInTheVocabulary() throws Exception {
        jdbc.update("UPDATE catalog.token SET meanings = ARRAY['fits here'] WHERE id = ?", lost);
        save(anna, lost);
        save(anna, tokenOf("w7"));

        due(anna).andExpect(jsonPath("$.cards[?(@.lemma == 'lost')].meanings[*]").value("fits here"))
                .andExpect(jsonPath("$.cards[?(@.lemma == 'w7')].meanings[*]").value("meaning"));
        mockMvc.perform(get("/api/vocab").with(as(anna, "MEMBER")))
                .andExpect(jsonPath("$.items[?(@.lemma == 'lost')].meanings[*]").value("fits here"));
    }

    @Test
    void oneSavedWordGetsFourMore() throws Exception {
        save(anna, lost);
        finish(anna, song);

        assertThat(waiting(anna)).isEqualTo(5);
        due(anna).andExpect(jsonPath("$.cards[?(@.saved == true)].lemma").value("lost"));
    }

    @Test
    void savedWordsCountFirstAndAllOfThemCount() throws Exception {
        for (String lemma : List.of("lost", "w2", "w3")) {
            save(anna, tokenOf(lemma));
        }
        play(anna, song);
        assertThat(waiting(anna)).isEqualTo(5);
        due(anna).andExpect(jsonPath("$.cards[?(@.saved == true)]").value(hasSize(3)));

        for (String lemma : List.of("w4", "w5", "w6", "w7")) {
            save(anna, tokenOf(lemma));
        }
        assertThat(waiting(anna)).isEqualTo(7);
    }

    @Test
    void aKnownWordTakesLongerBreaksUntilItIsLearned() throws Exception {
        save(anna, lost);
        String card = card(anna, "lost");
        for (int days : new int[]{3, 7, 14, 30}) {
            answer(anna, card, true).andExpect(status().isOk()).andExpect(jsonPath("$.learned").value(false));
            due(anna).andExpect(jsonPath("$.due").value(0));
            daysPass(anna, days - 1);
            due(anna).andExpect(jsonPath("$.due").value(0));
            daysPass(anna, 1);
            due(anna).andExpect(jsonPath("$.due").value(1));
        }
        due(anna).andExpect(jsonPath("$.cards[0].daysIfKnown").isEmpty());

        answer(anna, card, true).andExpect(jsonPath("$.learned").value(true)).andExpect(jsonPath("$.dueOn").isEmpty());
        daysPass(anna, 1);
        save(anna, lost);
        due(anna).andExpect(jsonPath("$.due").value(0));
    }

    @Test
    void theLastAnswerCanBeUndoneOnce() throws Exception {
        save(anna, lost);
        String card = card(anna, "lost");
        answer(anna, card, true);

        undo(anna, card).andExpect(status().isNoContent());
        undo(anna, card).andExpect(status().isNotFound());
        due(anna).andExpect(jsonPath("$.due").value(1)).andExpect(jsonPath("$.cards[0].daysIfKnown").value(3));
        answer(anna, card, false).andExpect(status().isOk());
        daysPass(anna, 1);
        undo(anna, card).andExpect(status().isNotFound()); // yesterday's answer stays
    }

    @Test
    void aLearnedWordCanBeUndoneToo() throws Exception {
        save(anna, lost);
        String card = card(anna, "lost");
        jdbc.update("UPDATE learning.review_progress SET known_in_a_row = 4 WHERE card_id = ?::uuid", card);
        answer(anna, card, true).andExpect(jsonPath("$.learned").value(true));

        undo(anna, card).andExpect(status().isNoContent());
        due(anna).andExpect(jsonPath("$.due").value(1));
    }

    @Test
    void aRemovedWordComesBackOnlyBySavingItAgain() throws Exception {
        save(anna, lost);
        finish(anna, song);
        String card = card(anna, "lost");
        remove(anna, card).andExpect(status().isNoContent());
        remove(anna, card).andExpect(status().isNotFound());
        answer(anna, card, true).andExpect(status().isNotFound());
        finish(anna, song);
        due(anna).andExpect(jsonPath("$.due").value(2));

        save(anna, lost);
        due(anna).andExpect(jsonPath("$.due").value(3));
    }

    @Test
    void deletingASavedWordTakesItsCardAway() throws Exception {
        String saved = JsonPath.read(save(anna, lost).andReturn().getResponse().getContentAsString(), "$.word.id");
        mockMvc.perform(delete("/api/vocab/" + saved).with(as(anna, "MEMBER"))).andExpect(status().isNoContent());

        due(anna).andExpect(jsonPath("$.due").value(0));
    }

    @Test
    void aWordFromTwoSongsIsOneCardAndItsLinesTakeTurns() throws Exception {
        save(anna, lost);
        UUID other = song("PUBLISHED");
        save(anna, token(line(other, 0, "andere Zeile", null), 1, "NOUN", word("lost")));

        due(anna).andExpect(jsonPath("$.due").value(1)).andExpect(jsonPath("$.cards[0].line.text").value("andere Zeile"));
        answer(anna, card(anna, "lost"), false);
        daysPass(anna, 1);
        due(anna).andExpect(jsonPath("$.cards[0].line.text").value("erste Zeile"));
    }

    @Test
    void nothingFromAnUnpublishedSong() throws Exception {
        finish(anna, song);
        assertThat(waiting(anna)).isEqualTo(5);
        jdbc.update("UPDATE catalog.song SET status = 'READY_FOR_REVIEW', published_at = NULL WHERE id = ?", song);

        due(anna).andExpect(jsonPath("$.due").value(0)).andExpect(jsonPath("$.cards").isEmpty());
    }

    @Test
    void theDayFollowsTheLearnersTimezone() throws Exception {
        save(anna, lost);
        String card = card(anna, "lost");
        // the two ends of the world never share a day for long: 26 hours lie between them
        jdbc.update("UPDATE learning.learner SET timezone = 'Pacific/Kiritimati' WHERE account_id = ?", anna);
        answer(anna, card, false);
        LocalDate there = LocalDate.now(ZoneId.of("Pacific/Kiritimati"));
        assertThat(dueOn(card)).isEqualTo(there.plusDays(1));

        jdbc.update("UPDATE learning.learner SET timezone = 'Etc/GMT+12' WHERE account_id = ?", anna);
        jdbc.update("UPDATE learning.review_progress SET due_on = ? WHERE card_id = ?::uuid", there, card);
        due(anna).andExpect(jsonPath("$.due").value(0));
    }

    @Test
    void aDoubleClickCountsOnce() throws Exception {
        save(anna, lost);
        String card = card(anna, "lost");
        Callable<String> click = () -> answer(anna, card, true).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        try (var threads = Executors.newFixedThreadPool(6)) {
            var answers = threads.invokeAll(Collections.nCopies(12, click)).stream().map(done -> done.resultNow()).distinct().toList();
            assertThat(answers).hasSize(1);
        }

        assertThat(jdbc.queryForObject("SELECT known_in_a_row FROM learning.review_progress WHERE exercise = 'CARD' AND card_id = ?::uuid", Integer.class, card)).isEqualTo(1);
    }

    @Test
    void openingTheReviewTwiceAtTheSameMomentBringsFiveWords() throws Exception {
        play(anna, song);
        play(anna, songWith("x1", "x2", "x3", "x4", "x5"));
        Callable<Integer> open = () -> due(anna).andReturn().getResponse().getStatus();
        try (var threads = Executors.newFixedThreadPool(4)) {
            assertThat(threads.invokeAll(Collections.nCopies(8, open)).stream().map(done -> done.resultNow()).toList()).containsOnly(200);
        }

        assertThat(waiting(anna)).isEqualTo(5);
    }

    @Test
    void theSongsOfAGuestBringWordsToo() throws Exception {
        mockMvc.perform(post("/api/me/guest-import").contentType(MediaType.APPLICATION_JSON)
                .content("{\"completedSongs\": [\"" + song + "\"]}").with(as(anna, "MEMBER"))).andExpect(status().isOk());

        assertThat(waiting(anna)).isEqualTo(5);
    }

    @Test
    void aFinishedSongMakesTheDayDoneAlsoTheSecondTime() throws Exception {
        week(anna).andExpect(jsonPath("$.today.done").value(false)).andExpect(jsonPath("$.days.length()").value(7))
                .andExpect(jsonPath("$.days[6].state").value("OPEN")).andExpect(jsonPath("$.days[5].state").value("NOT_YET_HERE"));
        finish(anna, song);
        daysPass(anna, 2);
        week(anna).andExpect(jsonPath("$.days[4].state").value("DONE")).andExpect(jsonPath("$.days[5].state").value("MISSED"))
                .andExpect(jsonPath("$.today.songFinished").value(false));

        finish(anna, song);
        week(anna).andExpect(jsonPath("$.today.done").value(true)).andExpect(jsonPath("$.today.songFinished").value(true))
                .andExpect(jsonPath("$.days[6].state").value("DONE"));
    }

    @Test
    void threeReviewedWordsMakeTheDayDoneAndAnUndoTakesItBack() throws Exception {
        finish(anna, song);
        daysPass(anna, 1);
        List<String> words = ids(anna);
        answer(anna, words.get(0), true);
        answer(anna, words.get(1), false);
        week(anna).andExpect(jsonPath("$.today.done").value(false)).andExpect(jsonPath("$.today.reviewedWords").value(2))
                .andExpect(jsonPath("$.today.wordsNeeded").value(3));
        String third = words.get(2);
        answer(anna, third, true);
        week(anna).andExpect(jsonPath("$.today.done").value(true));

        undo(anna, third);
        week(anna).andExpect(jsonPath("$.today.done").value(false));
    }

    @Test
    void afterThreeDaysASummaryCountsEachWordByItsLastAnswer() throws Exception {
        finish(anna, song);
        List<String> words = ids(anna);
        answer(anna, words.get(0), true);
        String second = words.get(1);
        answer(anna, second, true);
        String third = words.get(2);
        answer(anna, third, false);
        daysPass(anna, 1);
        answer(anna, third, true);
        jdbc.update("UPDATE learning.review_progress SET due_on = current_date - 1 WHERE card_id = ?::uuid", second);
        answer(anna, second, false);
        daysPass(anna, 1);
        week(anna).andExpect(jsonPath("$.summary").isEmpty());

        daysPass(anna, 1);
        jdbc.update("UPDATE learning.review_progress SET known_in_a_row = 5, due_on = NULL WHERE card_id = ?::uuid", third);
        week(anna).andExpect(jsonPath("$.summary.known").value(2)).andExpect(jsonPath("$.summary.notYet").value(1))
                .andExpect(jsonPath("$.learned").value(1));
        daysPass(anna, 3);
        week(anna).andExpect(jsonPath("$.summary").isEmpty()); // nothing was reviewed in the newest three days
    }

    @Test
    void cardsAndGapsKeepTheirOwnProgress() throws Exception {
        save(anna, lost);
        String word = card(anna, "lost");
        answer(anna, word, true).andExpect(status().isOk());
        due(anna).andExpect(jsonPath("$.due").value(0));
        gaps(anna).andExpect(jsonPath("$.due").value(0)); // not twice on one day
        daysPass(anna, 1);
        gaps(anna).andExpect(jsonPath("$.due").value(1)).andExpect(jsonPath("$.cards[0].id").value(word))
                .andExpect(jsonPath("$.cards[0].daysIfKnown").value(3));

        answerGap(anna, word, false).andExpect(status().isOk());
        week(anna).andExpect(jsonPath("$.today.reviewedWords").value(1));
        mockMvc.perform(delete(REVIEWS + word + "/answer?exercise=gaps").with(as(anna, "MEMBER"))).andExpect(status().isNoContent());
        gaps(anna).andExpect(jsonPath("$.due").value(1));
        due(anna).andExpect(jsonPath("$.due").value(0));

        mockMvc.perform(get(REVIEWS + "due?exercise=quiz").with(as(anna, "MEMBER"))).andExpect(status().isBadRequest());
    }

    @Test
    void removingAWordFromOneExerciseLeavesTheOther() throws Exception {
        save(anna, lost);
        String word = card(anna, "lost");
        removeGap(anna, word).andExpect(status().isNoContent());
        removeGap(anna, word).andExpect(status().isNotFound());
        gaps(anna).andExpect(jsonPath("$.due").value(0));
        answer(anna, word, true).andExpect(status().isOk());

        daysPass(anna, 1);
        save(anna, lost); // brings the gap back, and the card goes on where it was
        gaps(anna).andExpect(jsonPath("$.due").value(1));
        due(anna).andExpect(jsonPath("$.due").value(0));

        remove(anna, word).andExpect(status().isNoContent());
        gaps(anna).andExpect(jsonPath("$.due").value(1));
    }

    @Test
    void deletingASavedWordTakesItOutOfBoth() throws Exception {
        String saved = JsonPath.read(save(anna, lost).andReturn().getResponse().getContentAsString(), "$.word.id");
        due(anna).andExpect(jsonPath("$.due").value(1));
        mockMvc.perform(delete("/api/vocab/" + saved).with(as(anna, "MEMBER"))).andExpect(status().isNoContent());

        due(anna).andExpect(jsonPath("$.due").value(0));
        gaps(anna).andExpect(jsonPath("$.due").value(0));
    }

    @Test
    void aWordLearnedInOneOrBothExercisesCountsOnce() throws Exception {
        save(anna, lost);
        String word = card(anna, "lost");
        jdbc.update("UPDATE learning.review_progress SET known_in_a_row = 4 WHERE card_id = ?::uuid", word);
        answerGap(anna, word, true).andExpect(jsonPath("$.learned").value(true));
        week(anna).andExpect(jsonPath("$.learned").value(1));
        daysPass(anna, 1);
        due(anna).andExpect(jsonPath("$.due").value(1)); // the card goes on

        answer(anna, word, true).andExpect(jsonPath("$.learned").value(true));
        week(anna).andExpect(jsonPath("$.learned").value(1));
    }

    @Test
    void aNounInAGapHasItsArticleAlsoWithAnAdjectiveBetween() throws Exception {
        UUID other = song("PUBLISHED");
        UUID text = line(other, 0, "Auf dem alten Berg geht die Sonne", null);
        sung(text, 0, "Auf", "ADP", 0, null);
        sung(text, 1, "dem", "DET", 4, null);
        sung(text, 2, "alten", "ADJ", 8, null);
        UUID mountain = sung(text, 3, "Berg", "NOUN", 14, word("Berg"));
        UUID goes = sung(text, 4, "geht", "VERB", 19, word("gehen"));
        sung(text, 5, "die", "PRON", 24, null);
        UUID sun = sung(text, 6, "Sonne", "NOUN", 28, word("Sonne"));
        for (UUID token : List.of(mountain, goes, sun)) {
            save(anna, token);
        }

        nextTurn(anna);
        gaps(anna).andExpect(jsonPath("$.cards[?(@.lemma == 'Berg')].line.words[0].article.start").value(4))
                .andExpect(jsonPath("$.cards[?(@.lemma == 'Berg')].line.words[0].article.end").value(7))
                .andExpect(jsonPath("$.cards[?(@.lemma == 'gehen')].line.words[0].article.start").isEmpty())
                .andExpect(jsonPath("$.cards[?(@.lemma == 'Sonne')].line.words[0].article.start").isEmpty()); // no article here
    }

    @Test
    void aWordThatIsNoLongerInItsLineHasNoGap() throws Exception {
        save(anna, lost);
        jdbc.update("UPDATE catalog.token SET dictionary_entry_id = NULL, match_status = 'UNMATCHED' WHERE line_id = ? AND dictionary_entry_id = ?", firstLine, word("lost"));

        gaps(anna).andExpect(jsonPath("$.due").value(0));
        due(anna).andExpect(jsonPath("$.due").value(1));
    }

    @Test
    void theWeekIsOnlyForTheLearnerThemselves() throws Exception {
        finish(anna, song);

        week(UUID.randomUUID()).andExpect(jsonPath("$.today.done").value(false));
        mockMvc.perform(get("/api/me/week")).andExpect(status().isUnauthorized());
    }

    @Test
    void nobodyReachesSomebodyElsesCards() throws Exception {
        save(anna, lost);
        String card = card(anna, "lost");
        UUID ben = UUID.randomUUID();
        answer(ben, card, true).andExpect(status().isNotFound());
        remove(ben, card).andExpect(status().isNotFound());
        answer(anna, card, true);
        undo(ben, card).andExpect(status().isNotFound());
        due(ben).andExpect(jsonPath("$.due").value(0));

        mockMvc.perform(get(REVIEWS + "due")).andExpect(status().isUnauthorized());
        mockMvc.perform(post(REVIEWS + card + "/answer").contentType(MediaType.APPLICATION_JSON).content("{}").with(as(anna, "MEMBER")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(REVIEWS + card + "/answer").contentType(MediaType.APPLICATION_JSON)
                .content("{\"recall\": \"KNOWN\", \"mistake\": \"FORM\"}").with(as(anna, "MEMBER"))).andExpect(status().isBadRequest());
    }

    @Test
    void manyCardsNeedAsManyQueriesAsOneAndALimitStillCountsAll() throws Exception {
        finish(anna, song);
        due(anna);
        clearInvocations(meanings, lines);

        mockMvc.perform(get(REVIEWS + "due?limit=2").with(as(anna, "MEMBER")))
                .andExpect(jsonPath("$.due").value(3)).andExpect(jsonPath("$.cards.length()").value(2));

        verify(meanings, times(1)).of(any());
        verify(lines, times(1)).clips(any());
    }

    @Test
    void aWordThatWaitsInBothExercisesTakesTurnsAndNeverComesTwiceOnOneDay() throws Exception {
        play(anna, song);
        List<String> cards = ids(anna);
        List<String> gaps = gapIds(anna);
        assertThat(cards).hasSize(3).doesNotContainAnyElementsOf(gaps);
        assertThat(gaps).hasSize(2);

        answer(anna, cards.getFirst(), true);
        assertThat(gapIds(anna)).containsExactlyInAnyOrderElementsOf(gaps); // the word isn't a gap on the same day
        undo(anna, cards.getFirst());
        daysPass(anna, 1);
        nextTurn(anna);
        assertThat(gapIds(anna)).containsExactlyInAnyOrderElementsOf(cards);
        assertThat(ids(anna)).containsExactlyInAnyOrderElementsOf(gaps);

        String learnedAsCard = ids(anna).getFirst();
        jdbc.update("UPDATE learning.review_progress SET known_in_a_row = 5, due_on = NULL WHERE exercise = 'CARD' AND card_id = ?::uuid", learnedAsCard);
        assertThat(gapIds(anna)).as("nothing to take turns with any more").contains(learnedAsCard);
    }

    @Test
    void aSavedWordIsACardFirst() throws Exception {
        save(anna, lost);
        save(anna, tokenOf("w7"));

        due(anna).andExpect(jsonPath("$.due").value(2));
        gaps(anna).andExpect(jsonPath("$.due").value(0));
    }

    @Test
    void moreWordsInAGapAreForTheGaps() throws Exception {
        mockMvc.perform(post(REVIEWS + "more?exercise=gaps").with(as(anna, "MEMBER"))).andExpect(status().isOk());

        counts(anna).andExpect(jsonPath("$.cards").value(0));
    }

    @Test
    void aHintKeepsTheBreakAndTheMistakeIsRemembered() throws Exception {
        save(anna, lost);
        String word = card(anna, "lost");
        jdbc.update("UPDATE learning.review_progress SET known_in_a_row = 2 WHERE card_id = ?::uuid", word);
        mockMvc.perform(post(REVIEWS + word + "/answer?exercise=gaps").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recall\": \"HELPED\", \"mistake\": \"ARTICLE\"}").with(as(anna, "MEMBER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.learned").value(false));

        assertThat(jdbc.queryForMap("SELECT known, helped, mistake, day + 7 - due_on AS off FROM learning.review_log r JOIN learning.review_progress g USING (card_id, exercise) WHERE card_id = ?::uuid", word))
                .containsEntry("known", false).containsEntry("helped", true).containsEntry("mistake", "ARTICLE").containsEntry("off", 0);
    }

    @Test
    void theOrderIsMixedAndStaysTheSameAfterAReload() throws Exception {
        for (int i = 0; i < 9; i++) {
            save(anna, songToken("m" + i));
        }
        List<String> order = ids(anna);

        assertThat(ids(anna)).isEqualTo(order);
        nextTurn(anna);
        assertThat(gapIds(anna)).as("another order in the other exercise").hasSameElementsAs(order).isNotEqualTo(order);
    }

    @Test
    void openedAgainWithoutAnAnswerOneWordIsAnotherOne() throws Exception {
        play(anna, song);
        List<String> before = ids(anna);
        List<String> gapsBefore = gapIds(anna);

        again(anna, "cards").andExpect(jsonPath("$.due").value(3));

        assertThat(ids(anna)).hasSize(3);
        assertThat(ids(anna).stream().filter(before::contains)).as("one of three is new").hasSize(2);
        assertThat(gapIds(anna)).as("the other exercise keeps its words").containsExactlyElementsOf(gapsBefore);
        daysPass(anna, 1);
        assertThat(waiting(anna)).as("an exchanged word isn't one more of today's five").isEqualTo(5);
    }

    @Test
    void inALongRoundTwoWordsAreOtherOnes() throws Exception {
        UUID many = songWith("m1", "m2", "m3", "m4", "m5", "m6", "m7", "m8", "m9");
        play(anna, many);
        more(anna);
        List<String> before = ids(anna);
        assertThat(before).hasSizeGreaterThanOrEqualTo(4);

        again(anna, "cards");

        assertThat(ids(anna).stream().filter(before::contains)).hasSize(before.size() - 2);
    }

    @Test
    void savedAndAnsweredWordsAreNeverExchanged() throws Exception {
        save(anna, lost);
        play(anna, song);
        gaps(anna);
        for (String card : ids(anna)) {
            answer(anna, card, false);
        }
        daysPass(anna, 1);
        List<String> cards = ids(anna);

        again(anna, "cards");

        assertThat(ids(anna)).isNotEmpty().containsExactlyInAnyOrderElementsOf(cards);
    }

    @Test
    void withoutOtherWordsInTheSongTheWordsStay() throws Exception {
        play(anna, songWith("s1", "s2", "s3"));
        List<String> before = ids(anna);

        again(anna, "cards");

        assertThat(ids(anna)).containsExactlyElementsOf(before);
    }

    private ResultActions again(UUID account, String exercise) throws Exception {
        return mockMvc.perform(post(REVIEWS + "again").param("exercise", exercise).with(as(account, "MEMBER"))).andExpect(status().isOk());
    }

    private ResultActions due(UUID account) throws Exception {
        return mockMvc.perform(get(REVIEWS + "due").with(as(account, "MEMBER"))).andExpect(status().isOk());
    }

    private List<String> ids(UUID account) throws Exception {
        return JsonPath.read(due(account).andReturn().getResponse().getContentAsString(), "$.cards[*].id");
    }

    private List<String> gapIds(UUID account) throws Exception {
        return JsonPath.read(gaps(account).andReturn().getResponse().getContentAsString(), "$.cards[*].id");
    }

    /** In both exercises together. */
    private int waiting(UUID account) throws Exception {
        int cards = JsonPath.read(due(account).andReturn().getResponse().getContentAsString(), "$.due");
        int gaps = JsonPath.read(gaps(account).andReturn().getResponse().getContentAsString(), "$.due");
        return cards + gaps;
    }

    private UUID songToken(String lemma) {
        UUID line = line(song("PUBLISHED"), 0, "eine Zeile", null);
        return token(line, 0, "NOUN", word(lemma));
    }

    private ResultActions more(UUID account) throws Exception {
        return mockMvc.perform(post(REVIEWS + "more").with(as(account, "MEMBER"))).andExpect(status().isOk());
    }

    private ResultActions counts(UUID account) throws Exception {
        return mockMvc.perform(get(REVIEWS + "count").with(as(account, "MEMBER"))).andExpect(status().isOk());
    }

    private Integer pickedFromOtherSongs(UUID account) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM learning.review_card c
                WHERE c.learner_id = ? AND NOT EXISTS (SELECT FROM learning.played_song p WHERE p.learner_id = c.learner_id AND p.song_id = c.song_id)
                """, Integer.class, account);
    }

    private ResultActions songs(UUID account) throws Exception {
        return mockMvc.perform(get(REVIEWS + "songs").with(as(account, "MEMBER"))).andExpect(status().isOk());
    }

    /** What the player reports after ten seconds. */
    private void play(UUID account, UUID songId) throws Exception {
        mockMvc.perform(put("/api/continue-listening/" + songId).contentType(MediaType.APPLICATION_JSON).content("{\"positionMs\": 5000}")
                .with(as(account, "MEMBER"))).andExpect(status().isNoContent());
    }

    private UUID songWith(String... lemmas) {
        UUID id = song("PUBLISHED");
        UUID only = line(id, 0, "eine Zeile", null);
        for (int i = 0; i < lemmas.length; i++) {
            token(only, i, "NOUN", word(lemmas[i]));
        }
        return id;
    }

    private ResultActions week(UUID account) throws Exception {
        return mockMvc.perform(get("/api/me/week").with(as(account, "MEMBER"))).andExpect(status().isOk());
    }

    private String card(UUID account, String lemma) throws Exception {
        List<String> ids = JsonPath.read(due(account).andReturn().getResponse().getContentAsString(), "$.cards[?(@.lemma == '" + lemma + "')].id");
        return ids.getFirst();
    }

    private ResultActions answer(UUID account, String card, boolean known) throws Exception {
        return mockMvc.perform(post(REVIEWS + card + "/answer").contentType(MediaType.APPLICATION_JSON)
                .content("{\"recall\": \"" + (known ? "KNOWN" : "MISSED") + "\"}").with(as(account, "MEMBER")));
    }

    private ResultActions gaps(UUID account) throws Exception {
        return mockMvc.perform(get(REVIEWS + "due?exercise=gaps").with(as(account, "MEMBER"))).andExpect(status().isOk());
    }

    private ResultActions answerGap(UUID account, String card, boolean known) throws Exception {
        return mockMvc.perform(post(REVIEWS + card + "/answer?exercise=gaps").contentType(MediaType.APPLICATION_JSON)
                .content("{\"recall\": \"" + (known ? "KNOWN" : "MISSED") + "\"}").with(as(account, "MEMBER")));
    }

    private ResultActions removeGap(UUID account, String card) throws Exception {
        return mockMvc.perform(delete(REVIEWS + card + "?exercise=gaps").with(as(account, "MEMBER")));
    }

    private UUID sung(UUID lineId, int index, String surface, String type, int start, UUID entryId) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO catalog.token (id, line_id, token_index, surface, lemma, part_of_speech, morph, char_start, char_end, dictionary_entry_id, match_status)
                VALUES (?, ?, ?, ?, ?, ?, '{}', ?, ?, ?, ?)
                """, id, lineId, index, surface, surface, type, start, start + surface.length(), entryId, entryId == null ? "UNMATCHED" : "MATCHED");
        return id;
    }

    private ResultActions undo(UUID account, String card) throws Exception {
        return mockMvc.perform(delete(REVIEWS + card + "/answer").with(as(account, "MEMBER")));
    }

    private ResultActions remove(UUID account, String card) throws Exception {
        return mockMvc.perform(delete(REVIEWS + card).with(as(account, "MEMBER")));
    }

    private ResultActions finish(UUID account, UUID songId) throws Exception {
        return mockMvc.perform(post("/api/progress/songs/" + songId + "/complete").with(as(account, "MEMBER"))).andExpect(status().isNoContent());
    }

    private ResultActions save(UUID account, UUID token) throws Exception {
        return mockMvc.perform(post("/api/vocab").contentType(MediaType.APPLICATION_JSON)
                .content("{\"tokenId\": \"" + token + "\"}").with(as(account, "MEMBER"))).andExpect(status().is2xxSuccessful());
    }

    /** Cards become gaps and gaps become cards, as on the next day. */
    private void nextTurn(UUID account) {
        jdbc.update("UPDATE learning.review_card SET turn = 1 - turn WHERE learner_id = ?", account);
    }

    /** Moves everything that happened into the past instead of the clock into the future. Whose turn it is stays. */
    private void daysPass(UUID account, int days) {
        jdbc.update("""
                UPDATE learning.review_log SET day = day - 10000 - ?, due_before = due_before - ?
                WHERE card_id IN (SELECT id FROM learning.review_card WHERE learner_id = ?)
                """, days, days, account);
        // in two steps, because two days next to each other would be equal for a moment
        jdbc.update("UPDATE learning.review_log SET day = day + 10000 WHERE card_id IN (SELECT id FROM learning.review_card WHERE learner_id = ?)", account);
        jdbc.update("UPDATE learning.review_card SET created_at = created_at - make_interval(days => ?) WHERE learner_id = ?", days, account);
        jdbc.update("UPDATE learning.review_progress SET due_on = due_on - ? WHERE card_id IN (SELECT id FROM learning.review_card WHERE learner_id = ?)", days, account);
        jdbc.update("UPDATE learning.played_song SET played_on = played_on - ? WHERE learner_id = ?", days, account);
        jdbc.update("UPDATE learning.song_day SET day = day - ? WHERE learner_id = ?", days, account);
        jdbc.update("UPDATE learning.learner SET created_at = created_at - make_interval(days => ?) WHERE account_id = ?", days, account);
    }

    private LocalDate dueOn(String card) {
        return jdbc.queryForObject("SELECT due_on FROM learning.review_progress WHERE exercise = 'CARD' AND card_id = ?::uuid", LocalDate.class, card);
    }

    private UUID tokenOf(String lemma) {
        return jdbc.queryForObject("SELECT id FROM catalog.token WHERE line_id = ? AND dictionary_entry_id = ?", UUID.class, firstLine, word(lemma));
    }

    /** Always the same type, because the song decides here what is worth a card. */
    private UUID word(String lemma) {
        return jdbc.queryForObject("""
                INSERT INTO dictionary.dictionary_entry (lemma, part_of_speech, gender, meanings, source)
                VALUES (?, 'VERB', NULL, ARRAY['meaning'], 'manual')
                ON CONFLICT ON CONSTRAINT dictionary_entry_identity DO UPDATE SET meanings = excluded.meanings
                RETURNING id
                """, UUID.class, lemma);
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

    private UUID line(UUID songId, int index, String text, String translation) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO catalog.song_line (id, song_id, line_index, raw_text, start_ms, end_ms, contextual_translation)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, id, songId, index, text, index * 2000, index * 2000 + 1500, translation);
        return id;
    }

    private UUID token(UUID lineId, int index, String type, UUID entryId) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO catalog.token (id, line_id, token_index, surface, lemma, part_of_speech, morph, char_start, char_end, dictionary_entry_id, match_status)
                VALUES (?, ?, ?, 'Wort', 'Wort', ?, '{}', ?, ?, ?, 'MATCHED')
                """, id, lineId, index, type, index * 5, index * 5 + 4, entryId);
        return id;
    }
}
