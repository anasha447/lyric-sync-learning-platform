package de.anashabib.lyricsync.learning.domain.model.enums;

/** How a word is practised. Each way has its own progress: recognising a word is easier than writing it. */
public enum Exercise {

    CARD,
    /** "Fill the gap": the learner hears the line and types the word. */
    GAP
}
