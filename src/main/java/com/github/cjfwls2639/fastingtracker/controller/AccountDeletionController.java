package com.github.cjfwls2639.fastingtracker.controller;

import com.github.cjfwls2639.fastingtracker.service.AccountDeletionService;
import com.github.cjfwls2639.fastingtracker.service.GoogleTokenVerifier;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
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
                ? null : verifyGoogle(request.idToken());
        accounts.delete(userId, request.password(), google);
        return ResponseEntity.noContent().build();
    }

    private GoogleTokenVerifier.Account verifyGoogle(String idToken) {
        GoogleTokenVerifier configured = verifier.orElseThrow(
                () -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        try {
            return configured.verifyForDeletion(idToken);
        } catch (ResponseStatusException e) {
            // 앱의 JWT 만료(401)와 재인증 실패(403)를 구분한다.
            if (e.getStatusCode().value() == 401) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Google 본인 확인에 실패했습니다.");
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
