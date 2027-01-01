package de.anashabib.lyricsync.catalog.domain.model;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Where a file lives in storage. Named by its content, so the bytes behind a key never change. */
public sealed interface MediaKey permits AudioKey, CoverKey {

    String value();

    String contentType();

    static String hashOf(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every JVM ships SHA-256", e);
        }
    }
}
