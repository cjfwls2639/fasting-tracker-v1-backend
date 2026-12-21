package com.github.cjfwls2639.fastingtracker.controller;

import com.github.cjfwls2639.fastingtracker.service.AccountDeletionService;
import com.github.cjfwls2639.fastingtracker.service.GoogleTokenVerifier;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import com.github.cjfwls2639.fastingtracker.service.GoogleDeletionFailure;
import org.springframework.web.bind.annotation.ExceptionHandler;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@RestController
@SecurityRequirement(name = "bearerAuth")
public class AccountDeletionController {
    private final AccountDeletionService accounts;
    private final Optional<GoogleTokenVerifier> verifier;

    public AccountDeletionController(AccountDeletionService accounts, Optional<GoogleTokenVerifier> verifier) {
        this.accounts = accounts;
        this.verifier = verifier;
    }

    @PostMapping("/users/me/verify-google")
    public ResponseEntity<Void> checkGoogle(@AuthenticationPrincipal Long userId,
                                            @Valid @RequestBody GoogleCheck request) {
        if (userId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        accounts.checkGoogle(userId, verifyGoogle(request.idToken(), request.nonce()));
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(GoogleDeletionFailure.class)
    public ResponseEntity<Void> googleError(GoogleDeletionFailure failure) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .header("X-Google-Check", failure.code().name()).build();
    }

    public record GoogleCheck(
            @NotBlank @Size(max = 8192) String idToken,
            @NotBlank @Size(min = 16, max = 128) String nonce
    ) {
        @Override public String toString() { return "GoogleCheck[redacted]"; }
    }

    @PostMapping("/users/me/delete")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Long userId,
                                       @Valid @RequestBody DeleteRequest request) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!request.confirmed() || !request.hasOneCredential()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "탈퇴 확인과 인증 수단 한 가지가 필요합니다.");
        }

        // 외부 인증은 DB 잠금을 잡기 전에 끝낸다.
        GoogleTokenVerifier.Account google = request.idToken() == null
                ? null : verifyGoogle(request.idToken(), null);
        accounts.delete(userId, request.password(), google);
        return ResponseEntity.noContent().build();
    }

    private GoogleTokenVerifier.Account verifyGoogle(String idToken, String expectedNonce) {
        GoogleTokenVerifier configured = verifier.orElseThrow(
                () -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        try {
            return expectedNonce == null
                    ? configured.verifyForDeletion(idToken)
                    : configured.verifyForDeletion(idToken, expectedNonce);
        } catch (ResponseStatusException e) {
            // 앱의 JWT 만료(401)와 재인증 실패(403)를 구분한다.
            if (e.getStatusCode().value() == 401) {
                throw new GoogleDeletionFailure(GoogleDeletionFailure.Code.TOKEN_INVALID);
            }
            throw e;
        }
    }

    public record DeleteRequest(boolean confirmed, @Size(max = 64) String password,
                                @Size(max = 8192) String idToken) {
        boolean hasOneCredential() {
            if (password != null) {
                return !password.isBlank() && idToken == null;
            }
            return idToken != null && !idToken.isBlank();
        }

        @Override
        public String toString() {
            return "DeleteRequest[redacted]";
        }
    }
}
