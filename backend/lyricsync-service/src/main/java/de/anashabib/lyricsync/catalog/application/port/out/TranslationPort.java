package de.anashabib.lyricsync.catalog.application.port.out;

import java.util.List;

public interface TranslationPort {

    /**
     * Translates lyric lines from German to English.
     *
     * @param songText the whole song, which helps to translate a short line
     * @return one translation per line, in the same order
     * @throws TranslationException when there are no translations to be had now
     */
    List<String> translate(List<String> lines, String songText);
}
