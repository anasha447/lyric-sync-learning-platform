package de.anashabib.lyricsync.statistics.adapter.in.web;

import de.anashabib.lyricsync.statistics.application.port.in.StatisticsUseCase;
import de.anashabib.lyricsync.statistics.application.port.in.dto.LineStatistics;
import de.anashabib.lyricsync.statistics.application.port.in.dto.Period;
import de.anashabib.lyricsync.statistics.application.port.in.dto.SearchStatistics;
import de.anashabib.lyricsync.statistics.application.port.in.dto.SongOrder;
import de.anashabib.lyricsync.statistics.application.port.in.dto.SongStatistics;
import de.anashabib.lyricsync.statistics.application.port.in.dto.WordStatistics;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/statistics")
@RequiredArgsConstructor
class StatisticsController {

    private final StatisticsUseCase statistics;

    @GetMapping("/songs")
    List<SongStatistics> songs(@RequestParam(defaultValue = "TOTAL") SongOrder sort) {
        return statistics.songs(sort);
    }

    @GetMapping("/words")
    WordStatistics words(@RequestParam(defaultValue = "TOTAL") Period period) {
        return statistics.words(period);
    }

    @GetMapping("/searches")
    SearchStatistics searches(@RequestParam(defaultValue = "TOTAL") Period period) {
        return statistics.searches(period);
    }

    @GetMapping("/songs/{id}/lines")
    List<LineStatistics> lines(@PathVariable UUID id, @RequestParam(defaultValue = "TOTAL") Period period) {
        return statistics.lines(id, period)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No song with id " + id));
    }
}
