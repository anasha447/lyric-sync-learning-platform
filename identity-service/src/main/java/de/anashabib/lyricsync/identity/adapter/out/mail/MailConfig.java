package de.anashabib.lyricsync.identity.adapter.out.mail;

import de.anashabib.lyricsync.identity.application.port.out.MailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
class MailConfig {

    @Bean
    MailSender mailSender(@Value("${app.mail.resend.base-url}") String baseUrl,
                          @Value("${app.mail.resend.api-key}") String apiKey,
                          @Value("${app.mail.from}") String from,
                          @Value("${app.mail.site}") String site,
                          @Value("${app.mail.to-log}") boolean toLog) {
        if (!apiKey.isBlank()) {
            return new ResendMailSender(client(baseUrl, apiKey.strip(), Duration.ofSeconds(10)), from, site);
        }
        if (toLog) {
            return new LogMailSender(site);
        }
        // never silently into the log: the links in there open accounts
        throw new IllegalStateException("RESEND_API_KEY is missing. Make one at resend.com, or set MAIL_TO_LOG=true on your own computer");
    }

    static RestClient client(String baseUrl, String apiKey, Duration limit) {
        var http = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        http.setReadTimeout(limit);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(http)
                .defaultHeaders(headers -> headers.setBearerAuth(apiKey))
                .defaultHeader(HttpHeaders.USER_AGENT, "lyricsync/1.0") // Resend refuses requests without one
                .build();
    }
}
