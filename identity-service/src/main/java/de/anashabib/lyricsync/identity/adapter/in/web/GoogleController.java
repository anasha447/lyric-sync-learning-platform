package de.anashabib.lyricsync.identity.adapter.in.web;

import de.anashabib.lyricsync.identity.adapter.in.web.dto.AccountResponse;
import de.anashabib.lyricsync.identity.adapter.in.web.dto.LoginOptions;
import de.anashabib.lyricsync.identity.adapter.in.web.dto.PasswordRequest;
import de.anashabib.lyricsync.identity.application.port.in.GoogleSignInUseCase;
import de.anashabib.lyricsync.identity.application.port.in.exception.LinkNotValidException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The login itself starts at GET /api/auth/google (WebSecurityConfig) and ends in {@link GoogleReturn}. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Login")
class GoogleController {

    private final GoogleSettings settings;
    private final GoogleSignInUseCase google;
    private final AuthCookies cookies;

    @GetMapping("/options")
    @Operation(summary = "Which ways to sign in there are")
    LoginOptions options() {
        return new LoginOptions(settings.enabled());
    }

    @PostMapping("/google/link")
    @Operation(summary = "Connect Google with the account that already has this email", description = "Once, with the account's password. Then signs in.")
    ResponseEntity<AccountResponse> connect(@CookieValue(name = AuthCookies.GOOGLE_PROOF, required = false) String proof,
                                            @Valid @RequestBody PasswordRequest request) {
        if (proof == null) {
            throw new LinkNotValidException("This took too long. Choose \"Continue with Google\" again.");
        }
        var signedIn = google.connect(proof, request.password());
        HttpHeaders headers = cookies.of(signedIn);
        headers.add(HttpHeaders.SET_COOKIE, cookies.googleProof(null));
        return ResponseEntity.ok().headers(headers).cacheControl(CacheControl.noStore()).body(AccountResponse.of(signedIn.account()));
    }
}
