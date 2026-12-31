package de.anashabib.lyricsync.statistics.adapter.in.web.dto;

import de.anashabib.lyricsync.statistics.application.port.in.dto.ListenReport;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import static java.util.stream.Collectors.toMap;

/** Anybody can send this, so nobody can add much with one message. Only the song is required. */
public record ListenRequest(
        @NotNull(message = "is required") UUID songId,
        Boolean listened,
        Boolean finished,
        @Valid @Size(max = MOST, message = "has more than " + MOST + " words") List<@NotNull(message = "is empty") Lookup> lookups,
        @Valid @Size(max = MOST, message = "has more than " + MOST + " lines") List<@NotNull(message = "is empty") Replay> replays
) {
    private static final int MOST = 100;
    private static final int MOST_TIMES = 20;

    public record Lookup(@NotNull(message = "is required") UUID tokenId,
                         @Min(value = 1, message = "is less than 1") @Max(value = MOST_TIMES, message = "is more than " + MOST_TIMES) int times) {
    }

    public record Replay(@NotNull(message = "is required") UUID lineId,
                         @Min(value = 1, message = "is less than 1") @Max(value = MOST_TIMES, message = "is more than " + MOST_TIMES) int times) {
    }

    @AssertTrue(message = "is only possible for a listen")
    public boolean isFinishedAfterListening() {
        return !Boolean.TRUE.equals(finished) || Boolean.TRUE.equals(listened);
    }

    public ListenReport toReport() {
        return new ListenReport(songId, Boolean.TRUE.equals(listened), Boolean.TRUE.equals(finished),
                times(lookups, Lookup::tokenId, Lookup::times), times(replays, Replay::lineId, Replay::times));
    }

    /** Named twice still counts only up to the limit. */
    private static <T> Map<UUID, Integer> times(List<T> items, Function<T, UUID> id, Function<T, Integer> times) {
        return items == null ? Map.of()
                : items.stream().collect(toMap(id, times, (first, second) -> Math.min(MOST_TIMES, first + second)));
    }
}
