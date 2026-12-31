package de.anashabib.lyricsync.catalog.domain.model;

import de.anashabib.lyricsync.catalog.domain.model.enums.SecondOpinion;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

/** The tokens one run found in a song, and the words with a proven case, by line index. */
public record SongAnalysis(UUID songId, UUID runId, Map<Integer, List<Token>> tokensByLine, Map<Integer, List<CaseGroup>> casesByLine) {

    public SongAnalysis {
        tokensByLine = Map.copyOf(tokensByLine);
        casesByLine = Map.copyOf(casesByLine);
    }

    public SongAnalysis(UUID songId, UUID runId, Map<Integer, List<Token>> tokensByLine) {
        this(songId, runId, tokensByLine, Map.of());
    }

    /** The dictionary knows base forms better than the analysis, so a verb that decides a case gets its name from there. */
    public SongAnalysis withTokens(Map<Integer, List<Token>> tokens) {
        return new SongAnalysis(songId, runId, tokens, mapCases((line, group) -> !group.rule().decidedByVerb() ? group
                : tokens.getOrDefault(line, List.of()).stream()
                        .filter(token -> token.surface().equals(group.decidedBy()) && token.dictionaryEntryId() != null)
                        .findFirst()
                        .map(token -> group.decidedBy(token.separableLemma() == null ? token.lemma() : token.separableLemma()))
                        .orElse(group)));
    }

    public SongAnalysis withOpinions(BiFunction<Integer, CaseGroup, SecondOpinion> opinions) {
        return new SongAnalysis(songId, runId, tokensByLine, mapCases((line, group) -> group.with(opinions.apply(line, group))));
    }

    private Map<Integer, List<CaseGroup>> mapCases(BiFunction<Integer, CaseGroup, CaseGroup> change) {
        return casesByLine.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                line -> line.getValue().stream().map(group -> change.apply(line.getKey(), group)).toList()));
    }

    /**
     * Refuses an analysis of some other text. Learners tap words by these positions, so a token that
     * isn't exactly where it says would open the wrong word.
     */
    public void requireFits(Song song) {
        tokensByLine.forEach((lineIndex, tokens) -> {
            if (lineIndex < 0 || lineIndex >= song.lines().size()) {
                throw new IllegalArgumentException("The song has no line " + lineIndex);
            }
            requireFits(lineIndex, song.lines().get(lineIndex).rawText(), tokens);
        });
    }

    private static void requireFits(int lineIndex, String text, List<Token> tokens) {
        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);
            if (token.index() != i) {
                throw new IllegalArgumentException("Line " + lineIndex + " has token " + token.index() + " at position " + i);
            }
            if (token.charEnd() > text.length()
                    || !text.substring(token.charStart(), token.charEnd()).equals(token.surface())) {
                throw new IllegalArgumentException("Line " + lineIndex + " doesn't have '" + token.surface()
                        + "' at " + token.charStart());
            }
            Integer partner = token.partnerIndex();
            if (partner != null && (partner < 0 || partner >= tokens.size() || partner == i
                    || !Integer.valueOf(i).equals(tokens.get(partner).partnerIndex()))) {
                throw new IllegalArgumentException("Line " + lineIndex + ": '" + token.surface() + "' has no matching partner");
            }
        }
    }
}
