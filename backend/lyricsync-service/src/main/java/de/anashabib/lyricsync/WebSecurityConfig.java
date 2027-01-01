package de.anashabib.lyricsync;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Duration;
import java.util.Collection;
import java.util.Set;

/**
 * Who may ask for what. Every address is closed unless it is opened here, so a new one can't be forgotten.
 * The identity-service signs people in; here we only check its tokens, with its public keys.
 */
@Configuration
@ConditionalOnWebApplication // the dictionary import runs without a web server
class WebSecurityConfig {

    private static final String COOKIE = "access_token";
    private static final Set<String> WITHOUT_LOGIN = Set.of("/api/songs", "/api/search", "/api/categories", "/api/listens");
    // as in the identity-service, TokenSettings
    private static final String ISSUER = "lyricsync-identity";
    private static final String AUDIENCE = "lyricsync";

    @Bean
    SecurityFilterChain requests(HttpSecurity http, JsonMapper json, @Value("${app.login.origins}") Set<String> ours) {
        Problems problems = new Problems(json);
        return http
                .authorizeHttpRequests(ask -> ask
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll() // the answer to a request that was already checked
                        .requestMatchers(HttpMethod.GET, "/api/songs", "/api/songs/*", "/api/search",
                                "/api/categories", "/api/categories/*", "/media/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/listens", "/api/searches").permitAll()
                        // Traefik doesn't pass these on from the internet, and production has no API docs
                        .requestMatchers(HttpMethod.GET, "/actuator/**", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/me/**", "/api/progress/**", "/api/vocab/**", "/api/reviews/**",
                                "/api/favourites/**", "/api/continue-listening/**").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(login -> login
                        .bearerTokenResolver(WebSecurityConfig::tokenOf)
                        .authenticationEntryPoint(problems::signInFirst)
                        .accessDeniedHandler((request, response, denied) -> problems.write(response, HttpStatus.FORBIDDEN,
                                "Not allowed", "Your account may not do this."))
                        .jwt(token -> token.jwtAuthenticationConverter(rolesFromToken()))
                        .withObjectPostProcessor(new ObjectPostProcessor<BearerTokenAuthenticationFilter>() {
                            @Override
                            public <F extends BearerTokenAuthenticationFilter> F postProcess(F filter) {
                                // otherwise a missing identity-service would be a bare 500
                                filter.setAuthenticationFailureHandler(problems::signInFirst);
                                return filter;
                            }
                        }))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(problems::signInFirst))
                .addFilterBefore(new OriginFilter(ours, problems), BearerTokenAuthenticationFilter.class)
                .csrf(AbstractHttpConfigurer::disable) // OriginFilter does this job, without a token in every form
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .headers(headers -> headers
                        .cacheControl(HeadersConfigurer.CacheControlConfig::disable)
                        // whoever wants an answer to be kept has to say so, like SongController
                        .addHeaderWriter((request, response) -> {
                            if (!response.containsHeader(HttpHeaders.CACHE_CONTROL)) {
                                response.setHeader(HttpHeaders.CACHE_CONTROL, "private, no-store");
                            }
                        }))
                .build();
    }

    @Bean
    JwtDecoder tokens(@Value("${app.login.keys-url}") String keysUrl) {
        SimpleClientHttpRequestFactory quick = new SimpleClientHttpRequestFactory();
        quick.setConnectTimeout(Duration.ofSeconds(2));
        quick.setReadTimeout(Duration.ofSeconds(2));
        // fetched with the first token, kept for some minutes, and fetched again when a token names a new key
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(keysUrl).restOperations(new RestTemplate(quick)).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(ISSUER),
                new JwtClaimValidator<Collection<String>>(JwtClaimNames.AUD, audience -> audience != null && audience.contains(AUDIENCE))));
        return decoder;
    }

    /** Only where a login is needed: an old cookie must not turn the public songs into a 401, and a listen is counted without looking who it was. */
    private static String tokenOf(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (request.getCookies() == null || !path.startsWith("/api/") || WITHOUT_LOGIN.contains(path)
                || path.startsWith("/api/songs/") || path.startsWith("/api/categories/")) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (cookie.getName().equals(COOKIE) && !cookie.getValue().isEmpty()) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private static JwtAuthenticationConverter rolesFromToken() {
        JwtGrantedAuthoritiesConverter role = new JwtGrantedAuthoritiesConverter();
        role.setAuthoritiesClaimName("role");
        role.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(role);
        return converter;
    }

    /** Filters answer before our ApiExceptionHandler can, so they write the same shape themselves. */
    record Problems(JsonMapper json) {

        void signInFirst(HttpServletRequest request, HttpServletResponse response, AuthenticationException e) throws IOException {
            if (e instanceof AuthenticationServiceException) { // no keys, so nobody knows whether the token is right
                response.setHeader(HttpHeaders.RETRY_AFTER, "5");
                write(response, HttpStatus.SERVICE_UNAVAILABLE, "Login unavailable",
                        "We can't check your login right now. Please try again in a few seconds.");
                return;
            }
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            write(response, HttpStatus.UNAUTHORIZED, "Not signed in", "Please sign in first.");
        }

        void write(HttpServletResponse response, HttpStatus status, String title, String detail) throws IOException {
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
            problem.setTitle(title);
            response.setStatus(status.value());
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            json.writeValue(response.getOutputStream(), problem);
        }
    }
}
