package de.anashabib.lyricsync.learning.domain.model.enums;

/** How a learner tells words apart: nouns by their article. */
public enum WordKind {

    DER, DIE, DAS, VERB, OTHER;

    /**
     * @param partOfSpeech as the dictionary names it: NOUN, VERB, …
     * @param gender       MASCULINE, FEMININE, NEUTER or null
     */
    public static WordKind of(String partOfSpeech, String gender) {
        if ("VERB".equals(partOfSpeech)) {
            return VERB;
        }
        if (!"NOUN".equals(partOfSpeech) || gender == null) {
            return OTHER;
        }
        return switch (gender) {
            case "MASCULINE" -> DER;
            case "FEMININE" -> DIE;
            case "NEUTER" -> DAS;
            default -> OTHER;
        };
    }
}
