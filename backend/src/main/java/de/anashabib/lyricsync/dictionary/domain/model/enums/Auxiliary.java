package de.anashabib.lyricsync.dictionary.domain.model.enums;

/** The verb that builds the perfect: er hat gelacht, er ist gegangen. */
public enum Auxiliary {
    HABEN("hat"), SEIN("ist");

    private final String thirdPerson;

    Auxiliary(String thirdPerson) {
        this.thirdPerson = thirdPerson;
    }

    public String thirdPerson() {
        return thirdPerson;
    }
}
