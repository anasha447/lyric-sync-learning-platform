package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.domain.model.LyricsMark;

import java.util.List;

/** Somebody who reads lyrics and says where a word may be misheard. */
public interface ProofreadingPort {

    /** False without a key: then songs are analysed without this check. */
    boolean isSetUp();

    /**
     * Call it outside a transaction, it waits for another service.
     *
     * @param lines the whole song, each text once
     * @throws de.anashabib.lyricsync.catalog.application.port.out.exception.ProofreadingException without a usable answer
     */
    List<LyricsMark> read(List<String> lines);
}
