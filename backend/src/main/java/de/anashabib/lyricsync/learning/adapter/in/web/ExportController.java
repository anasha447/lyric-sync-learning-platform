package de.anashabib.lyricsync.learning.adapter.in.web;

import de.anashabib.lyricsync.learning.adapter.in.web.dto.ExportResponse;
import de.anashabib.lyricsync.learning.application.port.in.ExportUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.UUID;

/** Deleting is the identity-service's job: DELETE /api/auth/account. */
@RestController
@RequiredArgsConstructor
class ExportController {

    private static final String AS_FILE = ContentDisposition.attachment().filename("lyricsync-my-data.json").build().toString();

    private final ExportUseCase exports;

    @GetMapping("/api/me/export")
    ResponseEntity<ExportResponse> export(Principal account, @CookieValue("access_token") String token) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, AS_FILE)
                .body(ExportResponse.from(exports.export(UUID.fromString(account.getName()), token)));
    }
}
