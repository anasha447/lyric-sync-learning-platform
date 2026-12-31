package de.anashabib.lyricsync.learning.application.port.out;

import de.anashabib.lyricsync.learning.application.port.out.dto.StoredActivity;

import java.util.UUID;

public interface StoredActivityReader {

    StoredActivity of(UUID accountId);
}
