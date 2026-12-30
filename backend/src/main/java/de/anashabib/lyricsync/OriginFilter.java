package de.anashabib.lyricsync;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * Stops other websites from acting in a learner's name (CSRF). Browsers send the cookies along with some
 * requests from foreign pages, but they also say which page it was, and a page can't fake that.
 * The identity-service has the same filter.
 */
@RequiredArgsConstructor
class OriginFilter extends OncePerRequestFilter {

    private static final Set<String> READING = Set.of("GET", "HEAD", "OPTIONS");

    private final Set<String> ours;
    private final WebSecurityConfig.Problems problems;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (READING.contains(request.getMethod()) || (origin != null && ours.contains(origin))) {
            chain.doFilter(request, response);
            return;
        }
        problems.write(response, HttpStatus.FORBIDDEN, "Foreign origin", "This request didn't come from our own site.");
    }
}
