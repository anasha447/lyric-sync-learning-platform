package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort.StoredCase;
import de.anashabib.lyricsync.catalog.application.port.out.SecondOpinionPort;
import de.anashabib.lyricsync.catalog.application.port.out.SecondOpinionPort.Line;
import de.anashabib.lyricsync.catalog.application.port.out.SecondOpinionPort.Words;
import de.anashabib.lyricsync.catalog.domain.model.CaseGroup;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.enums.SecondOpinion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Gets a second opinion for every proven case, once: a new analysis only asks about what has none yet. */
@Component
@RequiredArgsConstructor
class CaseReviewer {

    private final CaseRepositoryPort cases;
    private final SecondOpinionPort ai;

    /** Call it outside a transaction: it waits for another service. */
    SongAnalysis review(Song song, SongAnalysis analysis) {
        Map<Question, SecondOpinion> known = new HashMap<>();
        cases.findBySong(song.id()).forEach((line, stored) -> stored.stream().map(StoredCase::group)
                .filter(group -> group.secondOpinion() != null)
                .forEach(group -> known.put(question(song, line, group), group.secondOpinion())));

        Map<String, List<Question>> missing = new LinkedHashMap<>(); // a chorus is asked about once
        analysis.casesByLine().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> entry.getValue().stream()
                .map(group -> question(song, entry.getKey(), group))
                .filter(question -> !known.containsKey(question))
                .forEach(question -> {
                    List<Question> ofLine = missing.computeIfAbsent(question.line(), line -> new ArrayList<>());
                    if (!ofLine.contains(question)) {
                        ofLine.add(question);
                    }
                }));
        if (!missing.isEmpty()) {
            List<List<Question>> asked = List.copyOf(missing.values());
            List<List<SecondOpinion>> answers = ai.ask(asked.stream()
                    .map(questions -> new Line(questions.getFirst().line(), questions.stream().map(Question::words).toList()))
                    .toList());
            for (int line = 0; line < asked.size(); line++) {
                for (int i = 0; i < asked.get(line).size(); i++) {
                    known.put(asked.get(line).get(i), answers.get(line).get(i));
                }
            }
        }
        return analysis.withOpinions((line, group) -> known.get(question(song, line, group)));
    }

    private static Question question(Song song, int line, CaseGroup group) {
        return new Question(song.lines().get(line).rawText(), new Words(group.startWithoutPreposition(), group.charEnd()));
    }

    private record Question(String line, Words words) {
    }
}
