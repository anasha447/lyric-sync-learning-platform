package de.anashabib.lyricsync.learning.application.port.in.dto;

import java.util.List;
import java.util.UUID;

/**
 * @param due   how many words wait today, also those that aren't in this answer
 * @param more  whether the played songs have more new words
 * @param begun whether the learner ever had a word to review
 */
public record DueReviews(int due, boolean more, boolean begun, List<Card> cards) {

    /**
     * Both sides of a card.
     *
     * @param plural      for nouns, null if unknown; like the tenses of a verb
     * @param saved       false if we picked the word from a played song
     * @param daysIfKnown when it comes back after "I know it"; null if it is learned then
     */
    public record Card(UUID id, String lemma, String partOfSpeech, String gender, List<String> meanings, String plural,
                       String present, String past, String perfect, boolean saved, Integer daysIfKnown, Line line) {
    }

    /**
     * @param translation null if the line has none
     * @param words       where the word stands in the text; two places for a separable verb, none if a new analysis lost it
     */
    public record Line(String songSlug, String songTitle, String text, String translation, String audioUrl,
                       int startMs, int endMs, List<Place> words) {
    }

    /**
     * From start up to, but without, end.
     *
     * @param article the der, die, das, den, dem or des of a noun, which is typed with it; null if there is none
     */
    public record Place(int start, int end, Article article) {
    }

    public record Article(int start, int end) {
    }
}
