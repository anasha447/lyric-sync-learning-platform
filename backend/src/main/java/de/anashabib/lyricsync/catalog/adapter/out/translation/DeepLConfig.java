package de.anashabib.lyricsync.catalog.adapter.out.translation;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
class DeepLConfig {

    @Bean
    DeepLTranslationAdapter deepLTranslationAdapter(
            @Value("${app.translation.deepl.base-url}") String baseUrl,
            @Value("${app.translation.deepl.api-key}") String apiKey,
            @Value("${app.translation.deepl.monthly-characters}") long monthlyCharacters) {
        var http = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        http.setReadTimeout(Duration.ofSeconds(30));
        RestClient deepl = RestClient.builder().baseUrl(baseUrl).requestFactory(http).build();
        return new DeepLTranslationAdapter(deepl, apiKey.strip(), monthlyCharacters, Duration.ofSeconds(1));
    }
}
