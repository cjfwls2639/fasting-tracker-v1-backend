package com.github.cjfwls2639.fastingtracker.service;

import com.github.cjfwls2639.fastingtracker.jwt.JwtProvider;
import com.github.cjfwls2639.fastingtracker.repository.RefreshSessionRepository;
import com.github.cjfwls2639.fastingtracker.repository.RefreshTokenRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class RefreshGuardTest {
    @Test
    void missingSessionStopsBeforeLockingTheToken() {
        var sessions = mock(RefreshSessionRepository.class);
        var tokens = mock(RefreshTokenRepository.class);
        var jwt = mock(JwtProvider.class);
        var auth = new AuthTokenService(jwt, sessions, tokens);
        when(tokens.findSessionIdByTokenHash(anyString())).thenReturn(Optional.of(7L));
        when(sessions.findByIdForUpdate(7L)).thenReturn(Optional.empty());

        assertTrue(auth.refresh("missing").isEmpty());
        verify(tokens, never()).findByTokenHashForUpdate(anyString());
        verifyNoInteractions(jwt);
    }
}
