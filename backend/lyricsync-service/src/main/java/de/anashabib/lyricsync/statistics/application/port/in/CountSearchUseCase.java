package de.anashabib.lyricsync.statistics.application.port.in;

public interface CountSearchUseCase {

    /** Counts one more search. A text that we don't want to keep counts nothing. */
    void count(String text);

    /** Deletes everything older than 12 months. */
    void forgetOld();
}
