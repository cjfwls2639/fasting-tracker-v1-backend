package com.github.cjfwls2639.fastingtracker.controller;

import com.github.cjfwls2639.fastingtracker.service.GoogleDeletionFailure;
import com.github.cjfwls2639.fastingtracker.service.GoogleTokenVerifier;
import com.github.cjfwls2639.fastingtracker.service.PasswordChallenges;
import com.github.cjfwls2639.fastingtracker.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Optional;

@RestController
@SecurityRequirement(name = "bearerAuth")
public class InitialPasswordController {
    private final UserService users;
    private final Optional<GoogleTokenVerifier> verifier;
    private final PasswordChallenges challenges = new PasswordChallenges(Clock.systemUTC());

    public InitialPasswordController(UserService users, Optional<GoogleTokenVerifier> verifier) {
        this.users = users;
        this.verifier = verifier;
    }

    @PostMapping("/users/me/password/challenge")
    public ResponseEntity<Challenge> begin(@AuthenticationPrincipal Long userId) {
        if (userId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (verifier.isEmpty()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        var me = users.getCurrentUser(userId);
        if (!me.googleLinked() || me.hasPassword()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Challenge(challenges.issue(userId)));
    }

    @PostMapping("/users/me/password")
    public ResponseEntity<Void> create(@AuthenticationPrincipal Long userId,
                                       @RequestBody InitialPasswordRequest request) {
        if (userId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (!request.valid()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);

        // 검증할 nonce는 서버가 해당 사용자에게 발급한 값만 사용한다.
        var configured = verifier.orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        String expectedNonce = challenges.consume(userId);
        GoogleTokenVerifier.Account google;
        try {
            google = configured.verifyForPassword(request.idToken(), expectedNonce);
        } catch (ResponseStatusException e) {
            if (e.getStatusCode().value() != 401) throw e;
            // 앱에서 JWT 갱신을 시도하지 않도록 Google 인증 실패는 403으로 구분한다.
            throw new GoogleDeletionFailure(GoogleDeletionFailure.Code.TOKEN_INVALID);
        }
        users.setInitialPassword(userId, google, request.password());
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(GoogleDeletionFailure.class)
    public ResponseEntity<Void> googleError(GoogleDeletionFailure failure) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .header("X-Google-Check", failure.code().name()).build();
    }

    public record Challenge(String nonce) {
        @Override public String toString() { return "Challenge[redacted]"; }
    }

    public record InitialPasswordRequest(String idToken, String password) {
        boolean valid() {
            return idToken != null && !idToken.isBlank() && idToken.length() <= 8192
                    && password != null && !password.isBlank() && password.length() >= 8
                    && password.length() <= 64 && password.getBytes(StandardCharsets.UTF_8).length <= 72;
        }

        @Override public String toString() { return "InitialPasswordRequest[redacted]"; }
    }
}
