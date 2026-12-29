package de.anashabib.lyricsync.dictionary.application.usecase;

import de.anashabib.lyricsync.dictionary.DictionaryImported;
import de.anashabib.lyricsync.dictionary.application.port.in.ImportDictionaryUseCase;
import de.anashabib.lyricsync.dictionary.application.port.in.dto.ImportSummary;
import de.anashabib.lyricsync.dictionary.application.port.out.DictionarySourcePort;
import de.anashabib.lyricsync.dictionary.application.port.out.DictionaryStorePort;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
class ImportDictionaryService implements ImportDictionaryUseCase {

    private static final int LOG_EVERY = 50_000;

    private final DictionarySourcePort source;
    private final DictionaryStorePort store;
    private final ApplicationEventPublisher events;

    // the news is saved with the new words, or not at all
    @Override
    @Transactional
    public ImportSummary importFrom(Path file) {
        log.info("Importing the dictionary from {}", file);
        AtomicLong read = new AtomicLong();
        try (Stream<SourceWord> words = source.read(file)) {
            ImportSummary summary = store.replaceImported(words.peek(word -> {
                if (read.incrementAndGet() % LOG_EVERY == 0) {
                    log.info("Read {} words", read);
                }
            }));
            log.info("Dictionary imported: {} words read, {} entries, {} forms",
                    read, summary.entries(), summary.forms());
            events.publishEvent(new DictionaryImported(summary.entries(), summary.forms()));
            return summary;
        }
    }
}
