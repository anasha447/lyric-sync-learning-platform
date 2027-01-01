package de.anashabib.lyricsync.catalog.adapter.in.messaging;

import de.anashabib.lyricsync.catalog.domain.model.CaseGroup;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseRule;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class SongAnalyzedMessageTest {

    @Test
    void wordNumbersBecomePlacesInTheLine() {
        assertThat(read("""
                , "cases": [{"case": "DATIV", "rule": "PREPOSITION", "firstToken": 0, "lastToken": 1, "decidedBy": 0}]
                """).casesByLine().get(3))
                .containsExactly(new CaseGroup(0, 8, "Mit dir", GrammarCase.DATIV, CaseRule.PREPOSITION, "Mit"));
    }

    @Test
    void anOlderMessageHasNoCases() {
        assertThat(read("").casesByLine()).isEmpty();
    }

    private static SongAnalysis read(String cases) {
        return JsonMapper.builder().build().readValue("""
                {"songId": "00000000-0000-0000-0000-000000000001", "runId": "00000000-0000-0000-0000-000000000002",
                 "lines": [{"index": 3, "tokens": [
                    {"index": 0, "text": "Mit", "start": 0, "end": 3, "lemma": "mit", "pos": "ADP", "morph": {}},
                    {"index": 1, "text": "dir", "start": 5, "end": 8, "lemma": "du", "pos": "PRON", "morph": {}}]%s}]}
                """.formatted(cases), SongAnalyzedMessage.class).toAnalysis();
    }
}
