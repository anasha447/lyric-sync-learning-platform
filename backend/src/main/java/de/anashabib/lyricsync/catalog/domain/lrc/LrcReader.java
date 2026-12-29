package de.anashabib.lyricsync.catalog.domain.lrc;

import de.anashabib.lyricsync.catalog.domain.validation.ValidationError;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns an {@code .lrc} file or pasted text into timed lines, or lists every mistake in it.
 * The size limits are checked before anything looks at the content.
 */
public class LrcReader {

    static final int MAX_BYTES = 200 * 1024; // a long song needs about 10 KB
    static final int MAX_LINE_CHARS = 500;   // the nlp-service accepts no longer line either

    private final LrcTextDecoder decoder = new LrcTextDecoder();
    private final LrcParser parser = new LrcParser();
    private final LrcValidator validator = new LrcValidator();

    /** Either the lines, or at least one error. */
    public record Result(List<LrcLine> lines, List<ValidationError> errors) {

        private static Result failed(List<ValidationError> errors) {
            return new Result(List.of(), List.copyOf(errors));
        }

        private static Result failed(String message) {
            return failed(List.of(ValidationError.fileLevel(message)));
        }
    }

    public Result read(byte[] file, Duration trackDuration) {
        if (file.length > MAX_BYTES) {
            return tooBig();
        }
        try {
            return readLines(decoder.decode(file).content(), trackDuration);
        } catch (UndecodableTextException e) {
            return Result.failed("Could not read .lrc file: " + e.getMessage());
        }
    }

    public Result read(String pastedText, Duration trackDuration) {
        if (pastedText.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return tooBig();
        }
        return readLines(pastedText, trackDuration);
    }

    private Result readLines(String text, Duration trackDuration) {
        List<ValidationError> tooLong = findTooLongLines(text);
        if (!tooLong.isEmpty()) {
            return Result.failed(tooLong);
        }
        ParsedLrc parsed = parser.parse(text, trackDuration);
        List<ValidationError> errors = validator.validate(parsed, trackDuration);
        return errors.isEmpty() ? new Result(parsed.lines(), List.of()) : Result.failed(errors);
    }

    // file-level, because an error's line index counts song lines, and this counts the lines of the file
    private static List<ValidationError> findTooLongLines(String text) {
        List<ValidationError> errors = new ArrayList<>();
        String[] lines = text.split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].length() > MAX_LINE_CHARS) {
                errors.add(ValidationError.fileLevel("Line " + (i + 1) + " of the lyrics has " + lines[i].length()
                        + " characters; at most " + MAX_LINE_CHARS + " are allowed"));
            }
        }
        return errors;
    }

    private static Result tooBig() {
        return Result.failed("The lyrics are too big: at most " + MAX_BYTES / 1024 + " KB are allowed");
    }
}
