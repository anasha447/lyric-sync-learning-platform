package de.anashabib.lyricsync.identity.adapter.in.web;

import de.anashabib.lyricsync.identity.adapter.in.web.dto.AccountResponse;
import de.anashabib.lyricsync.identity.adapter.in.web.dto.ChangePasswordRequest;
import de.anashabib.lyricsync.identity.adapter.in.web.dto.CredentialsRequest;
import de.anashabib.lyricsync.identity.adapter.in.web.dto.EmailRequest;
import de.anashabib.lyricsync.identity.adapter.in.web.dto.LinkRequest;
import de.anashabib.lyricsync.identity.adapter.in.web.dto.NewPasswordRequest;
import de.anashabib.lyricsync.identity.application.port.in.ChangePasswordUseCase;
import de.anashabib.lyricsync.identity.application.port.in.ConfirmEmailUseCase;
import de.anashabib.lyricsync.identity.application.port.in.SignInUseCase;
import de.anashabib.lyricsync.identity.application.port.in.SignOutUseCase;
import de.anashabib.lyricsync.identity.application.port.in.SignUpUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.SignedIn;
import de.anashabib.lyricsync.identity.application.port.in.exception.NotSignedInException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The tokens travel only in httpOnly cookies, so no script on a page can read them. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Login")
class AuthController {

    private final SignUpUseCase signUp;
    private final SignInUseCase signIn;
    private final SignOutUseCase signOut;
    private final ConfirmEmailUseCase confirmEmail;
    private final ChangePasswordUseCase changePassword;
    private final AuthCookies cookies;

    @PostMapping("/signup")
    @Operation(summary = "Create an account and sign in")
    ResponseEntity<AccountResponse> signUp(@Valid @RequestBody CredentialsRequest request) {
        return signedIn(HttpStatus.CREATED, signUp.signUp(request.toCredentials()));
    }

    @PostMapping("/login")
    @Operation(summary = "Sign in with email and password")
    ResponseEntity<AccountResponse> login(@Valid @RequestBody CredentialsRequest request) {
        return signedIn(HttpStatus.OK, signIn.signIn(request.toCredentials()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Get a new access token while the login is running")
    ResponseEntity<AccountResponse> refresh(@CookieValue(name = AuthCookies.REFRESH, required = false) String token) {
        return signedIn(HttpStatus.OK, signIn.renew(present(token)));
    }

    @PostMapping("/logout")
    @Operation(summary = "Sign out in this browser")
    ResponseEntity<Void> logout(@CookieValue(name = AuthCookies.REFRESH, required = false) String token) {
        if (token != null) {
            signOut.signOut(token);
        }
        return signedOut();
    }

    @PostMapping("/logout-all")
    @Operation(summary = "Sign out on every device")
    ResponseEntity<Void> logoutAll(@CookieValue(name = AuthCookies.REFRESH, required = false) String token) {
        signOut.signOutEverywhere(present(token));
        return signedOut();
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Confirm the email address with the link from the mail")
    ResponseEntity<Void> verifyEmail(@Valid @RequestBody LinkRequest request) {
        confirmEmail.confirm(request.token());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/verify-email/again")
    @Operation(summary = "Send the confirmation mail again", description = "At most 3 mails an hour; above that, nothing is sent.")
    ResponseEntity<Void> verifyEmailAgain(@CookieValue(name = AuthCookies.REFRESH, required = false) String token) {
        confirmEmail.sendAgain(present(token));
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/password/forgot")
    @Operation(summary = "Ask for a mail to set a new password", description = "The answer is the same with and without an account.")
    ResponseEntity<Void> forgotPassword(@Valid @RequestBody EmailRequest request) {
        changePassword.forgot(request.email());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/password/reset")
    @Operation(summary = "Set a new password with the link from the mail", description = "Signs out every device, and signs in here.")
    ResponseEntity<AccountResponse> resetPassword(@Valid @RequestBody NewPasswordRequest request) {
        return signedIn(HttpStatus.OK, changePassword.reset(request.toNewPassword()));
    }

    @PostMapping("/password/change")
    @Operation(summary = "Change the password while signed in", description = "Signs out every other device.")
    ResponseEntity<Void> changePassword(@CookieValue(name = AuthCookies.REFRESH, required = false) String token,
                                        @Valid @RequestBody ChangePasswordRequest request) {
        changePassword.change(present(token), request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    private static String present(String token) {
        if (token == null) {
            throw new NotSignedInException();
        }
        return token;
    }

    private ResponseEntity<AccountResponse> signedIn(HttpStatus status, SignedIn signedIn) {
        return ResponseEntity.status(status)
                .headers(cookies.of(signedIn))
                .cacheControl(CacheControl.noStore())
                .body(AccountResponse.of(signedIn.account()));
    }

    private ResponseEntity<Void> signedOut() {
        return ResponseEntity.noContent().headers(cookies.none()).cacheControl(CacheControl.noStore()).build();
    }
}
