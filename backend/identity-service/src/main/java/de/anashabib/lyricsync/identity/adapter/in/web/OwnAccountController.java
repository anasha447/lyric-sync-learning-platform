package de.anashabib.lyricsync.identity.adapter.in.web;

import de.anashabib.lyricsync.identity.adapter.in.web.dto.DeleteAccountRequest;
import de.anashabib.lyricsync.identity.application.port.in.OwnAccountUseCase;
import de.anashabib.lyricsync.identity.application.port.in.exception.NotSignedInException;
import de.anashabib.lyricsync.identity.domain.model.AccountData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/api/auth/account")
@RequiredArgsConstructor
@Tag(name = "Own account")
class OwnAccountController {

    private final OwnAccountUseCase own;
    private final AuthCookies cookies;

    /** The backend asks for this with the learner's own token, for the file with all their data. */
    @GetMapping
    @Operation(summary = "What we store about this account")
    ResponseEntity<AccountData> data(@CookieValue(name = AuthCookies.ACCESS, required = false) String token) {
        // not NotSignedInException: that deletes the cookies, but here only the short token may be over
        return (token == null ? Optional.<AccountData>empty() : own.data(token))
                .map(data -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(data))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    @DeleteMapping
    @Operation(summary = "Delete the account and everything about the learner",
            description = "Needs the password, or a login with Google in the last 10 minutes. Can't be undone.")
    ResponseEntity<Void> delete(@CookieValue(name = AuthCookies.REFRESH, required = false) String token,
                                @Valid @RequestBody(required = false) DeleteAccountRequest request) {
        if (token == null) {
            throw new NotSignedInException();
        }
        own.delete(token, request == null ? null : request.password());
        return ResponseEntity.noContent().headers(cookies.none()).cacheControl(CacheControl.noStore()).build();
    }
}
