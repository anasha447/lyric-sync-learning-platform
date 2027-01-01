package de.anashabib.lyricsync.dictionary.domain.model.enums;

/** The word types a learner can look up. */
public enum PartOfSpeech {
    NOUN,
    PROPER_NOUN,
    VERB,
    ADJECTIVE,
    ADVERB,
    PREPOSITION,
    CONJUNCTION,
    PRONOUN,
    DETERMINER,
    NUMERAL,
    PARTICLE,
    INTERJECTION,
    /** A preposition merged with its article: am, zum, ins. */
    CONTRACTION;

    public boolean hasGender() {
        return this == NOUN || this == PROPER_NOUN;
    }
}
