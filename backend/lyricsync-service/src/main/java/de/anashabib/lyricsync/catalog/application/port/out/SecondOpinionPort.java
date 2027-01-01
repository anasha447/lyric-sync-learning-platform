package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.domain.model.enums.SecondOpinion;

import java.util.List;

/** Somebody who knows German and doesn't know what our rules found. */
public interface SecondOpinionPort {

    /**
     * Never fails: an opinion is nice to have. Call it outside a transaction, it waits for another service.
     *
     * @param lines each line once
     * @return for every line one opinion per question, in the same order; null where there is no answer
     */
    List<List<SecondOpinion>> ask(List<Line> lines);

    record Line(String text, List<Words> questions) {
    }

    /** Where the words stand in the line's text; the end is exclusive. */
    record Words(int start, int end) {
    }
}
