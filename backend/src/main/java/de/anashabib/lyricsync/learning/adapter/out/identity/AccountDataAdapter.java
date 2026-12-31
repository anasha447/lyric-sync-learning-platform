package de.anashabib.lyricsync.learning.adapter.out.identity;

import de.anashabib.lyricsync.learning.application.port.in.exception.AccountDeletedException;
import de.anashabib.lyricsync.learning.application.port.out.AccountData;
import de.anashabib.lyricsync.learning.application.port.out.exception.AccountServiceDownException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

/** Asks with the learner's own token, so the backend never gets a key to all accounts. */
@Component
class AccountDataAdapter implements AccountData {

    private final RestClient identity;
    private final URI address;

    AccountDataAdapter(@Value("${app.login.keys-url}") URI keysUrl) {
        SimpleClientHttpRequestFactory quick = new SimpleClientHttpRequestFactory();
        quick.setConnectTimeout(Duration.ofSeconds(2));
        quick.setReadTimeout(Duration.ofSeconds(5));
        this.identity = RestClient.builder().requestFactory(quick).build();
        this.address = keysUrl.resolve("/api/auth/account"); // the same service as the keys
    }

    @Override
    public Map<String, Object> of(String accessToken) {
        try {
            Map<String, Object> data = identity.get().uri(address).header(HttpHeaders.COOKIE, "access_token=" + accessToken)
                    .retrieve().body(new ParameterizedTypeReference<>() {
                    });
            if (data == null) {
                throw new RestClientException("The answer was empty");
            }
            return data;
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new AccountDeletedException(); // the token was good enough for us a moment ago
        } catch (RestClientException e) {
            throw new AccountServiceDownException(e);
        }
    }
}
