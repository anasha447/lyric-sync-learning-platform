package de.anashabib.lyricsync.catalog.domain.model.enums;

public enum GrammarCase {
    AKKUSATIV("Akkusativ"),
    DATIV("Dativ");

    private final String label;

    GrammarCase(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
