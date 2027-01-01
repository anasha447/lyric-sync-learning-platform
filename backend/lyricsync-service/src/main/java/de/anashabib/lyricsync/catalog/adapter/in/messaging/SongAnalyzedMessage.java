package de.anashabib.lyricsync.catalog.adapter.in.messaging;

import com.fasterxml.jackson.annotation.JsonProperty;
import de.anashabib.lyricsync.catalog.domain.model.CaseGroup;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseRule;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** song.analyzed, exactly as the nlp-service sends it (backend/nlp-service/README.md). */
record SongAnalyzedMessage(UUID songId, UUID runId, List<Line> lines) {

    /** @param cases null in a message from before BE-6.5 */
    record Line(int index, List<Token> tokens, List<Case> cases) {

        List<CaseGroup> groups() {
            return cases == null ? List.of() : cases.stream().map(found -> found.toDomain(tokens)).toList();
        }
    }

    /** The first and last word of the group, and the one that settles the case, by their index in the line. */
    record Case(@JsonProperty("case") GrammarCase wordCase, CaseRule rule, int firstToken, int lastToken, int decidedBy) {

        CaseGroup toDomain(List<Token> tokens) {
            Token first = tokens.get(firstToken);
            Token last = tokens.get(lastToken);
            String surface = tokens.subList(firstToken, lastToken + 1).stream().map(Token::text).collect(Collectors.joining(" "));
            return new CaseGroup(first.start(), last.end(), surface, wordCase, rule, tokens.get(decidedBy).text());
        }
    }

    record Token(int index, String text, int start, int end, String lemma, String pos, Map<String, String> morph,
                 Integer partnerIndex, String separableLemma) {

        de.anashabib.lyricsync.catalog.domain.model.Token toDomain() {
            return new de.anashabib.lyricsync.catalog.domain.model.Token(
                    index, text, start, end, lemma, pos, morph, partnerIndex, separableLemma, null);
        }
    }

    SongAnalysis toAnalysis() {
        return new SongAnalysis(songId, runId, lines.stream().collect(Collectors.toMap(
                Line::index, line -> line.tokens().stream().map(Token::toDomain).toList())),
                lines.stream().filter(line -> !line.groups().isEmpty()).collect(Collectors.toMap(Line::index, Line::groups)));
    }
}
