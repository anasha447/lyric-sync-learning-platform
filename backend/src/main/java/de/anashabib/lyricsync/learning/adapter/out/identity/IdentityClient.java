package de.anashabib.lyricsync.learning.adapter.out.identity;

import de.anashabib.lyricsync.learning.application.port.in.exception.AccountDeletedException;
import de.anashabib.lyricsync.learning.application.port.out.exception.AccountServiceDownException;
import de.anashabib.lyricsync.learning.application.port.out.exception.NotAdminException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;

/** Asks the identity-service, always with the token of the person who asks us. So the backend never has a key to all accounts. */
@Component
class IdentityClient {

    private final RestClient identity;
    private final URI keysUrl;

    IdentityClient(@Value("${app.login.keys-url}") URI keysUrl) {
        SimpleClientHttpRequestFactory quick = new SimpleClientHttpRequestFactory();
        quick.setConnectTimeout(Duration.ofSeconds(2));
        quick.setReadTimeout(Duration.ofSeconds(5));
        this.identity = RestClient.builder().requestFactory(quick).build();
        this.keysUrl = keysUrl;
    }

    /**
     * @param path      with {placeholders} for the values, which are encoded
     * @return empty for a 404
     */
    <T> Optional<T> get(String accessToken, ParameterizedTypeReference<T> type, String path, Object... values) {
        URI address = UriComponentsBuilder.fromUri(keysUrl.resolve("/")) // the same service as the keys
                .uriComponents(UriComponentsBuilder.fromUriString(path).build())
                .encode().buildAndExpand(values).toUri();
        try {
            T answer = identity.get().uri(address).header(HttpHeaders.COOKIE, "access_token=" + accessToken).retrieve().body(type);
            if (answer == null) {
                throw new RestClientException("The answer was empty");
            }
            return Optional.of(answer);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new AccountDeletedException(); // the token was good enough for us a moment ago
        } catch (HttpClientErrorException.Forbidden e) {
            throw new NotAdminException();
        } catch (RestClientException e) {
            throw new AccountServiceDownException(e);
        }
    }
}
