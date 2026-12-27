package de.anashabib.lyricsync.dictionary.adapter.in.job;

import de.anashabib.lyricsync.dictionary.application.port.in.ImportDictionaryUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/**
 * The one-off import. Runs only when a file is named, for example with
 * {@code --app.dictionary.import-file=german.jsonl.gz --spring.main.web-application-type=none}.
 * Without a web server the application ends when the import does.
 */
@Component
@ConditionalOnProperty("app.dictionary.import-file")
@RequiredArgsConstructor
class DictionaryImportJob implements ApplicationRunner {

    private final ImportDictionaryUseCase importDictionary;
    private final ConfigurableApplicationContext application;

    @Value("${app.dictionary.import-file}")
    private Path file;

    @Override
    public void run(ApplicationArguments args) {
        importDictionary.importFrom(file);
        if (!(application instanceof WebServerApplicationContext)) {
            application.close(); // Spring's scheduler thread would keep the process alive forever
        }
    }
}
