package de.anashabib.lyricsync.catalog.config;

import de.anashabib.lyricsync.catalog.domain.lrc.LrcReader;
import de.anashabib.lyricsync.catalog.domain.validation.AudioValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LrcProcessingConfig {

    @Bean
    public LrcReader lrcReader() {
        return new LrcReader();
    }

    @Bean
    public AudioValidator audioValidator() {
        return new AudioValidator();
    }
}
