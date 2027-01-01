package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedCase;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedSong;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedToken;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongLine;
import de.anashabib.lyricsync.catalog.domain.model.Token;

import java.util.List;
import java.util.UUID;

/**
 * What the player needs: lines with times, their words with meanings, and where to fetch the audio. No admin fields.
 * A tap on a word needs no further request (ADR-0010).
 *
 * @param coverUrl null when the song uses generated artwork
 */
public record PublicSongResponse(UUID id, String slug, String title, String artist, String level, int durationMs,
                                 String audioUrl, String coverUrl, List<CategoryResponse> categories, List<Line> lines) {

    public record Line(int index, String text, int startMs, int endMs, boolean instrumental, String translation,
                       List<Word> tokens, List<Case> cases) {
        static Line from(SongLine l, List<PublishedToken> tokens, List<PublishedCase> cases) {
            return new Line(l.lineIndex(), l.rawText(), l.startMs(), l.endMs(), l.instrumental(),
                    l.contextualTranslation(), tokens.stream().map(Word::from).toList(),
                    cases.stream().map(c -> new Case(c.start(), c.end(), c.wordCase(), c.explanation())).toList());
        }
    }

    /**
     * Neighbouring words in Akkusativ or Dativ, with their preposition. Confirmed by an admin.
     *
     * @param explanation why; null if it isn't known
     */
    public record Case(int start, int end, GrammarCase wordCase, String explanation) {
    }

    /**
     * @param start where the word starts in the line's text, end is exclusive; both count like JavaScript does
     * @param pos   the word type; null, like the meanings are empty, for a word the dictionary doesn't have
     * @param plural "die Bäume"; the tenses of a verb follow: "er geht", "er ging", "er ist gegangen". Null if unknown
     */
    public record Word(UUID id, int index, String text, int start, int end, String lemma, String pos, String gender,
                       String separableLemma, UUID partnerTokenId, List<String> meanings,
                       String plural, String present, String past, String perfect) {
        static Word from(PublishedToken p) {
            Token t = p.token();
            return new Word(p.id(), t.index(), t.surface(), t.charStart(), t.charEnd(), t.lemma(), p.partOfSpeech(),
                    p.gender(), t.separableLemma(), p.partnerId(), p.meanings(),
                    p.forms().plural(), p.forms().present(), p.forms().past(), p.forms().perfect());
        }
    }

    public static PublicSongResponse from(PublishedSong published, String mediaBaseUrl) {
        Song song = published.song();
        return new PublicSongResponse(song.id(), song.slug().value(), song.title(), published.artistName(),
                song.cefrLevel().name(), song.durationMs(), mediaBaseUrl + "/" + song.audioKey().value(),
                song.cover() == null ? null : mediaBaseUrl + "/" + song.cover().key().value(),
                published.categories().stream().map(CategoryResponse::from).toList(),
                song.lines().stream().map(line -> Line.from(line, published.tokensOf(line.lineIndex()), published.casesOf(line.lineIndex()))).toList());
    }
}
