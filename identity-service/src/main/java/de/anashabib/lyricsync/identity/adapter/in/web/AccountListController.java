package de.anashabib.lyricsync.identity.adapter.in.web;

import de.anashabib.lyricsync.identity.application.port.in.ListAccountsUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.AccountPage;
import de.anashabib.lyricsync.identity.application.port.in.dto.AccountTotals;
import de.anashabib.lyricsync.identity.application.port.in.exception.AccessTokenOverException;
import de.anashabib.lyricsync.identity.domain.model.AccountOverview;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/** The backend asks for these with the admin's own token, and adds names and progress (GET /api/admin/users). */
@RestController
@RequestMapping("/api/auth/accounts")
@RequiredArgsConstructor
@Tag(name = "All accounts", description = "Only for admins")
class AccountListController {

    private final ListAccountsUseCase accounts;

    @GetMapping
    ResponseEntity<AccountPage> page(@CookieValue(name = AuthCookies.ACCESS, required = false) String token,
                                     @RequestParam(defaultValue = "") @Size(max = 254) String email,
                                     @RequestParam(defaultValue = "0") @Min(0) int page) {
        return notStored(accounts.page(given(token), email, page));
    }

    @GetMapping("/totals")
    ResponseEntity<AccountTotals> totals(@CookieValue(name = AuthCookies.ACCESS, required = false) String token) {
        return notStored(accounts.totals(given(token)));
    }

    @GetMapping("/{id}")
    ResponseEntity<AccountOverview> one(@CookieValue(name = AuthCookies.ACCESS, required = false) String token, @PathVariable UUID id) {
        return notStored(accounts.find(given(token), id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "There is no such account.")));
    }

    private static String given(String token) {
        if (token == null) {
            throw new AccessTokenOverException();
        }
        return token;
    }

    private static <T> ResponseEntity<T> notStored(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
