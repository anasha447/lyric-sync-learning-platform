package de.anashabib.lyricsync.learning.application.port.in.dto;

import java.util.List;

/**
 * A part of a long list, as the browser gets it.
 *
 * @param page counted from 0
 */
public record Page<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    public static final int SIZE = 20;

    public static <T> Page<T> of(List<T> items, int page, long totalItems) {
        return new Page<>(items, page, SIZE, totalItems, Math.toIntExact(Math.ceilDiv(totalItems, SIZE)));
    }
}
