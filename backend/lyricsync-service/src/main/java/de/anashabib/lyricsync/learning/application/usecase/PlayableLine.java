package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedLines.Clip;
import de.anashabib.lyricsync.learning.application.port.in.dto.DueReviews.Article;
import de.anashabib.lyricsync.learning.application.port.in.dto.DueReviews.Line;
import de.anashabib.lyricsync.learning.application.port.in.dto.DueReviews.Place;

import java.util.List;
import java.util.UUID;

/** A line of a song, ready to be played, with the places of one word in it. */
final class PlayableLine {

    private PlayableLine() {
    }

    static Line of(Clip clip, UUID entryId) {
        List<Place> places = clip.placesOf(entryId).stream().map(place -> new Place(place.start(), place.end(),
                place.article() == null ? null : new Article(place.article().start(), place.article().end()))).toList();
        return new Line(clip.line().songSlug(), clip.line().songTitle(), clip.line().text(), clip.line().translation(),
                clip.audioUrl(), clip.startMs(), clip.endMs(), places);
    }
}
