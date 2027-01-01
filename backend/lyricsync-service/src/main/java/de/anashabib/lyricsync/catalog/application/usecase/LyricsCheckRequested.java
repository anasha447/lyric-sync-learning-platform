package de.anashabib.lyricsync.catalog.application.usecase;

import java.util.UUID;

/** Only for this module. The outbox keeps it, so a restart doesn't lose the check. */
record LyricsCheckRequested(UUID songId, UUID checkId) {
}
