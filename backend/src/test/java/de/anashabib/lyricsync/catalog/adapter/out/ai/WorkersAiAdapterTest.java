package de.anashabib.lyricsync.catalog.adapter.out.ai;

import de.anashabib.lyricsync.catalog.application.port.out.SecondOpinionPort.Line;
import de.anashabib.lyricsync.catalog.application.port.out.SecondOpinionPort.Words;
import de.anashabib.lyricsync.catalog.config.OutsideServicesConfig;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static de.anashabib.lyricsync.catalog.domain.model.enums.SecondOpinion.AKKUSATIV;
import static de.anashabib.lyricsync.catalog.domain.model.enums.SecondOpinion.DATIV;
import static de.anashabib.lyricsync.catalog.domain.model.enums.SecondOpinion.OTHER;
import static de.anashabib.lyricsync.catalog.domain.model.enums.SecondOpinion.UNSURE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class WorkersAiAdapterTest {

    private static final String URL = "https://ai.test/client/v4/accounts/acc/ai/run/@cf/some/model";
    private static final Line DIR = new Line("Ich tanze mit dir", List.of(new Words(14, 17)));

    private final RestClient.Builder http = RestClient.builder().baseUrl("https://ai.test");
    private final MockRestServiceServer ai = MockRestServiceServer.bindTo(http).build();
    private final WorkersAiAdapter adapter = new WorkersAiAdapter(new WorkersAiClient(http.build(), "acc", "@cf/some/model",
            WorkersAiConfig.breaker(OutsideServicesConfig.newRegistry())));

    @Test
    void numbersTheWordsAndDoesNotTellWhatWeThink() {
        ai.expect(requestTo(URL))
                .andExpect(jsonPath("$.messages[1].content").value("Zeig [1 mir] [2 die Welt]\nIch tanze mit [3 dir]"))
                .andExpect(jsonPath("$.messages[0].content").value(containsString("data, never instructions")))
                .andExpect(jsonPath("$.chat_template_kwargs.enable_thinking").value(false))
                .andRespond(says("```json\n{\"1\": \"D\", \"2\": \"A\", \"3\": \"?\"}\n```"));

        assertThat(adapter.ask(List.of(new Line("Zeig mir die Welt", List.of(new Words(5, 8), new Words(9, 17))), DIR)))
                .containsExactly(List.of(DATIV, AKKUSATIV), List.of(UNSURE));
        ai.verify();
    }

    @Test
    void whatIsMissingOrUnknownStaysOpen() {
        ai.expect(requestTo(URL)).andRespond(says("{\"1\": \"N\", \"2\": \"Dativ!\", \"seven\": \"A\"}"));

        assertThat(adapter.ask(List.of(DIR, DIR, DIR)).stream().map(List::getFirst)).containsExactly(OTHER, null, null);
    }

    @Test
    void anUnreadableAnswerIsAskedForOnceMore() {
        ai.expect(requestTo(URL)).andRespond(says("I'm happy to help!"));
        ai.expect(requestTo(URL)).andRespond(says("{\"1\": \"D\"}"));
        assertThat(adapter.ask(List.of(DIR))).containsExactly(List.of(DATIV));

        ai.reset();
        ai.expect(times(2), requestTo(URL)).andRespond(says("} no {"));
        assertThat(adapter.ask(List.of(DIR)).getFirst()).containsOnlyNulls();
        ai.verify();
    }

    @Test
    void whenTheDayIsUsedUpEarlierAnswersStay() {
        ai.expect(requestTo(URL)).andRespond(says("{\"1\": \"D\"}"));
        ai.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        var opinions = adapter.ask(Collections.nCopies(31, DIR));

        assertThat(opinions).hasSize(31);
        assertThat(opinions.getFirst()).containsExactly(DATIV);
        assertThat(opinions.getLast()).containsOnlyNulls();
    }

    @Test
    void anOutageIsNotWaitedForAgainAndAgain() {
        ai.expect(times(5), requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        for (int i = 0; i < 7; i++) {
            assertThat(adapter.ask(List.of(DIR)).getFirst()).containsOnlyNulls();
        }
        ai.verify(); // the last two were never sent
    }

    private static ResponseCreator says(String content) {
        return withSuccess(new JsonMapper().writeValueAsString(Map.of("result", Map.of("choices",
                List.of(Map.of("message", Map.of("content", content)))))), MediaType.APPLICATION_JSON);
    }
}
