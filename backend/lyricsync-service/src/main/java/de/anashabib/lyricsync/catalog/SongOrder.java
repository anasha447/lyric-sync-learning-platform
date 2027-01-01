package de.anashabib.lyricsync.catalog;

import java.util.Arrays;
import java.util.stream.Collectors;

/** How the library can be sorted. Part of the catalog module's public API. */
public enum SongOrder {
    LATEST("latest"),
    /** In the last 30 days, so old songs don't stay on top for ever. */
    MOST_LISTENED("most-listened"),
    MOST_FAVOURITED("most-favourited"),
    SHORTEST("shortest");

    private final String code;

    SongOrder(String code) {
        this.code = code;
    }

    /** As it stands in an address. */
    public String code() {
        return code;
    }

    /** @throws IllegalArgumentException if there is no such order */
    public static SongOrder fromCode(String code) {
        return Arrays.stream(values()).filter(order -> order.code.equals(code)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("sort must be one of "
                        + Arrays.stream(values()).map(SongOrder::code).collect(Collectors.joining(", "))));
    }
}
