package com.github.cjfwls2639.fastingtracker.service;

import com.github.cjfwls2639.fastingtracker.dto.LoginResponse;
import com.github.cjfwls2639.fastingtracker.entity.RefreshSession;
import com.github.cjfwls2639.fastingtracker.entity.RefreshToken;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.jwt.JwtProvider;
import com.github.cjfwls2639.fastingtracker.repository.RefreshSessionRepository;
import com.github.cjfwls2639.fastingtracker.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class AuthTokenService {

    private static final int REFRESH_IDLE_DAYS = 30;

    private final JwtProvider jwtProvider;
    private final RefreshSessionRepository sessionRepository;
    private final RefreshTokenRepository tokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthTokenService(
            JwtProvider jwtProvider,
            RefreshSessionRepository sessionRepository,
            RefreshTokenRepository tokenRepository
    ) {
        this.jwtProvider = jwtProvider;
        this.sessionRepository = sessionRepository;
        this.tokenRepository = tokenRepository;
    }

    @Transactional
    public LoginResponse issue(User user) {
        LocalDateTime expiresAt = LocalDateTime.now(ZoneOffset.UTC)
                .plusDays(REFRESH_IDLE_DAYS);

        RefreshSession session = sessionRepository.save(
                new RefreshSession(user, expiresAt)
        );
        return issueTokens(session);
    }

    @Transactional
    public Optional<LoginResponse> refresh(String refreshToken) {
        String tokenHash = hashRefreshToken(refreshToken);
        RefreshSession session = lockSession(tokenHash).orElse(null);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        if (session == null || !session.isActiveAt(now)) {
            return Optional.empty();
        }

        RefreshToken token = tokenRepository.findByTokenHashForUpdate(tokenHash).orElse(null);
        if (token == null) {
            return Optional.empty();
        }
        if (token.isUsed()) {
            // 교체된 토큰이 다시 오면 같은 세션의 새 토큰도 갱신에 쓸 수 없게 한다.
            session.revoke(now);
            return Optional.empty();
        }

        token.markUsed(now);
        session.extendExpiry(now.plusDays(REFRESH_IDLE_DAYS));
        return Optional.of(issueTokens(session));
    }

    private LoginResponse issueTokens(RefreshSession session) {
        String accessToken = jwtProvider.createToken(session.getUserId());
        String refreshToken = generateRefreshToken();
        tokenRepository.save(new RefreshToken(session, hashRefreshToken(refreshToken)));
        return new LoginResponse(accessToken, refreshToken);
    }

    private String generateRefreshToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashRefreshToken(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    @Transactional
    public void logout(String refreshToken) {
        RefreshSession session = lockSession(hashRefreshToken(refreshToken)).orElse(null);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        if (session != null && session.isActiveAt(now)) {
            session.revoke(now);
        }
    }

    private Optional<RefreshSession> lockSession(String tokenHash) {
        return tokenRepository.findSessionIdByTokenHash(tokenHash)
                .flatMap(sessionRepository::findByIdForUpdate);
    }
}