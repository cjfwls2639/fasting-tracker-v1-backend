package com.github.cjfwls2639.fastingtracker.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.List;

@Component
@ConditionalOnProperty(name = "google.client.id")
public class GoogleTokenVerifier {

    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();

    private final GoogleIdTokenVerifier verifier;

    public GoogleTokenVerifier(@Value("${google.client.id}") String webClientId) {
        if (webClientId.isBlank()) {
            throw new IllegalArgumentException("Google Web Client ID must not be blank.");
        }

        verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), JSON_FACTORY)
                .setAudience(List.of(webClientId))
                .build();
    }

    public Account verify(String encodedToken) {
        return verify(encodedToken, false, null);
    }

    public Account verifyForDeletion(String encodedToken) {
        return verify(encodedToken, true, null);
    }

    public Account verifyForDeletion(String encodedToken, String expectedNonce) {
        return verify(encodedToken, true, expectedNonce);
    }

    public Account verifyForPassword(String encodedToken, String expectedNonce) {
        if (expectedNonce == null || expectedNonce.isBlank()) throw invalidToken();
        return verify(encodedToken, true, expectedNonce);
    }

    private Account verify(String encodedToken, boolean requireFreshToken, String expectedNonce) {
        GoogleIdToken token;
        try {
            token = GoogleIdToken.parse(JSON_FACTORY, encodedToken);
        } catch (IOException | IllegalArgumentException exception) {
            throw invalidToken();
        }

        GoogleIdToken.Payload payload = token.getPayload();
        if (payload.getExpirationTimeSeconds() == null
                || payload.getIssuedAtTimeSeconds() == null) {
            throw invalidToken();
        }

        try {
            if (!verifier.verify(token)) {
                throw invalidToken();
            }
        } catch (IllegalArgumentException | ClassCastException exception) {
            throw invalidToken();
        } catch (IOException | GeneralSecurityException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Google 로그인 검증에 실패했습니다.",
                    exception
            );
        }

        if (requireFreshToken) {
            // 탈퇴와 최초 비밀번호 설정에 쓰는 재인증 정책. 일반 로그인과 연동에는 적용하지 않는다.
            GoogleDeletionFailure.checkClaims(
                    java.time.Instant.now().getEpochSecond(), payload.getIssuedAtTimeSeconds(),
                    payload.getExpirationTimeSeconds(), expectedNonce, payload.get("nonce"));
        }

        String subject = payload.getSubject();
        String email = payload.getEmail();
        if (subject == null || subject.isBlank() || subject.length() > 255
                || email == null || email.isBlank() || email.length() > 255
                || !Boolean.TRUE.equals(payload.getEmailVerified())) {
            throw invalidToken();
        }

        String nickname = "Google 사용자";
        if (payload.get("name") instanceof String name && !name.isBlank() && name.length() <= 255) {
            nickname = name;
        }

        return new Account(subject, email, nickname);
    }

    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "유효하지 않은 Google 로그인입니다."
        );
    }

    public record Account(String subject, String email, String nickname) {
    }
}