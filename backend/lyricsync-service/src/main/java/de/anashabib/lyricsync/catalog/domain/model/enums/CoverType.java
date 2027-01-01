package de.anashabib.lyricsync.catalog.domain.model.enums;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Stream;

/** The picture formats every browser shows. No SVG: it can contain scripts. */
public enum CoverType {
    JPEG("jpg", "image/jpeg"), PNG("png", "image/png"), WEBP("webp", "image/webp");

    private static final byte[] PNG_START = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private final String extension;
    private final String contentType;

    CoverType(String extension, String contentType) {
        this.extension = extension;
        this.contentType = contentType;
    }

    /** Looks at the bytes: the file name and the Content-Type header are whatever the client says. */
    public static Optional<CoverType> of(byte[] image) {
        if (image.length > 3 && (image[0] & 0xFF) == 0xFF && (image[1] & 0xFF) == 0xD8 && (image[2] & 0xFF) == 0xFF) {
            return Optional.of(JPEG);
        }
        if (image.length > PNG_START.length && Arrays.equals(image, 0, PNG_START.length, PNG_START, 0, PNG_START.length)) {
            return Optional.of(PNG);
        }
        if (image.length > 12 && text(image, 0).equals("RIFF") && text(image, 8).equals("WEBP")) {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }

    public static CoverType ofExtension(String extension) {
        return Stream.of(values()).filter(type -> type.extension.equals(extension)).findFirst().orElseThrow();
    }

    public String extension() {
        return extension;
    }

    public String contentType() {
        return contentType;
    }

    private static String text(byte[] image, int from) {
        return new String(image, from, 4, StandardCharsets.ISO_8859_1);
    }
}
