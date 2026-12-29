package de.anashabib.lyricsync.catalog.adapter.in.messaging;

import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** song.analyzed, exactly as the nlp-service sends it (nlp-service/README.md). */
record SongAnalyzedMessage(UUID songId, UUID runId, List<Line> lines) {

    record Line(int index, List<Token> tokens) {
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
                Line::index, line -> line.tokens().stream().map(Token::toDomain).toList())));
    }
}
