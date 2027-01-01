package de.anashabib.lyricsync.identity.adapter.in.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.endpoint.RestClientAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenValidator;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.json.JsonMapper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Spring Security does only the exchange with Google here. Everything else in this service is open on purpose:
 * it is where people sign in, and each request brings its own proof (a password, a link or the refresh token).
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(GoogleSettings.class)
class WebSecurityConfig {

    private static final String GOOGLE = "google";
    private static final String START = "/api/auth/google"; // the browser goes here after a click on the button
    private static final String CALLBACK = START + "/callback";

    @Bean
    SecurityFilterChain security(HttpSecurity http, GoogleSettings google, GoogleReturn googleReturn, AuthCookies cookies,
                                 JsonMapper json, @Value("${app.site}") String site) {
        http.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable) // OriginFilter does this
                .requestCache(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);
        if (google.enabled()) {
            var registrations = new InMemoryClientRegistrationRepository(registration(google, site));
            var requests = new DefaultOAuth2AuthorizationRequestResolver(registrations);
            requests.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
            var tokenClient = new RestClientAuthorizationCodeTokenResponseClient();
            tokenClient.setRestClient(RestClient.builder().requestFactory(patient())
                    .configureMessageConverters(converters -> converters.disableDefaults()
                            .addCustomConverter(new FormHttpMessageConverter()).addCustomConverter(new OAuth2AccessTokenResponseHttpMessageConverter()))
                    .defaultStatusHandler(new OAuth2ErrorResponseErrorHandler()).build());
            http.oauth2Login(login -> login
                    .loginPage("/login") // of the web app; without it, Spring would make a page of its own
                    .loginProcessingUrl(CALLBACK)
                    .clientRegistrationRepository(registrations)
                    .authorizedClientRepository(new ForgetGoogleTokens())
                    .authorizationEndpoint(start -> start.authorizationRequestResolver(new OnlyGoogle(requests))
                            .authorizationRequestRepository(new StartedGoogleLogins(registrations.findByRegistrationId(GOOGLE), cookies, json)))
                    .tokenEndpoint(token -> token.accessTokenResponseClient(tokenClient))
                    .successHandler(googleReturn)
                    .failureHandler(googleReturn));
        }
        return http.build();
    }

    /** Checks Google's signature on what it says about a person. */
    @Bean
    JwtDecoderFactory<ClientRegistration> googleTokens(GoogleSettings google) {
        JwtDecoder[] decoder = new JwtDecoder[1]; // one for all requests, because it keeps Google's keys
        return registration -> {
            synchronized (decoder) {
                if (decoder[0] == null) {
                    NimbusJwtDecoder made = NimbusJwtDecoder.withJwkSetUri(google.keysUri()).restOperations(new RestTemplate(patient())).build();
                    made.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(), new OidcIdTokenValidator(registration)));
                    decoder[0] = made;
                }
                return decoder[0];
            }
        };
    }

    private static ClientRegistration registration(GoogleSettings google, String site) {
        return ClientRegistration.withRegistrationId(GOOGLE)
                .clientId(google.clientId().strip()).clientSecret(google.clientSecret().strip())
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(site + CALLBACK)
                .scope("openid", "email") // no name and no picture: we don't need them
                .authorizationUri(google.authorizationUri()).tokenUri(google.tokenUri())
                .jwkSetUri(google.keysUri()).issuerUri(google.issuer())
                .build(); // without a user info address: the ID token already has all we need
    }

    private static JdkClientHttpRequestFactory patient() {
        var http = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        http.setReadTimeout(Duration.ofSeconds(5));
        return http;
    }

    /** Spring would take every address below /api/auth for the name of a login provider, also /api/auth/login. */
    private record OnlyGoogle(DefaultOAuth2AuthorizationRequestResolver requests) implements OAuth2AuthorizationRequestResolver {

        @Override
        public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
            return "GET".equals(request.getMethod()) && START.equals(request.getRequestURI()) ? requests.resolve(request, GOOGLE) : null;
        }

        @Override
        public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String registration) {
            return requests.resolve(request, registration);
        }
    }

    /** We asked who this is, and never act for them at Google. So its tokens aren't kept, not even in memory. */
    private static final class ForgetGoogleTokens implements OAuth2AuthorizedClientRepository {

        @Override
        public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(String registration, Authentication who, HttpServletRequest request) {
            return null;
        }

        @Override
        public void saveAuthorizedClient(OAuth2AuthorizedClient client, Authentication who, HttpServletRequest request, HttpServletResponse response) {
            // on purpose
        }

        @Override
        public void removeAuthorizedClient(String registration, Authentication who, HttpServletRequest request, HttpServletResponse response) {
            // on purpose
        }
    }
}
