package de.anashabib.lyricsync.statistics.application.usecase;

import de.anashabib.lyricsync.statistics.application.port.in.CountSearchUseCase;
import de.anashabib.lyricsync.statistics.application.port.out.TotalsStore;
import de.anashabib.lyricsync.statistics.domain.model.SearchedText;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
class CountSearchService implements CountSearchUseCase {

    private static final int MONTHS = 12;

    private final TotalsStore totals;

    @Override
    public void count(String text) {
        SearchedText.of(text).ifPresent(searched -> totals.addSearch(StatisticsDay.today(), searched.value()));
    }

    @Override
    public void forgetOld() {
        totals.deleteSearchesBefore(StatisticsDay.today().minusMonths(MONTHS));
    }
}
