package de.anashabib.lyricsync.catalog.domain.lrc;

import java.util.List;
import java.util.Map;

record ParsedLrc(Map<String, String> metadata, List<LrcLine> lines) {}
