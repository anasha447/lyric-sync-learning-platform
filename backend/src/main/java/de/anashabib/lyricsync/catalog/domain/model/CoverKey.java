package de.anashabib.lyricsync.catalog.domain.model;

import de.anashabib.lyricsync.catalog.domain.model.enums.CoverType;

import java.util.regex.Pattern;

/** Where a cover lives in storage: {@code cover/<sha256>.<jpg|png|webp>}. */
public record CoverKey(String value) implements MediaKey {
    private static final Pattern FORMAT = Pattern.compile("cover/[0-9a-f]{64}\\.(jpg|png|webp)");

    public CoverKey {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Not a cover key: '" + value + "'");
        }
    }

    public static CoverKey of(byte[] content, CoverType type) {
        return new CoverKey("cover/" + MediaKey.hashOf(content) + "." + type.extension());
    }

    @Override
    public String contentType() {
        return CoverType.ofExtension(value.substring(value.lastIndexOf('.') + 1)).contentType();
    }
}
