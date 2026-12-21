package com.github.cjfwls2639.fastingtracker.service;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.UUID;

// 단일 서버용. 재시작 시 진행 중인 본인 확인만 다시 시작하면 된다.
public final class PasswordChallenges {
    private record Pending(String nonce, Instant expiresAt) {}
    private final LinkedHashMap<Long, Pending> pending = new LinkedHashMap<>();
    private final Clock clock;

    public PasswordChallenges(Clock clock) {
        this.clock = clock;
    }

    public synchronized String issue(Long userId) {
        Instant now = clock.instant();
        pending.remove(userId);
        while (!pending.isEmpty() && (pending.size() >= 4096
                || !pending.firstEntry().getValue().expiresAt().isAfter(now))) {
            pending.pollFirstEntry();
        }
        String nonce = UUID.randomUUID().toString();
        pending.put(userId, new Pending(nonce, now.plusSeconds(300)));
        return nonce;
    }

    public synchronized String consume(Long userId) {
        Pending challenge = pending.remove(userId);
        if (challenge == null || !challenge.expiresAt().isAfter(clock.instant())) {
            throw new GoogleDeletionFailure(GoogleDeletionFailure.Code.TOKEN_STALE);
        }
        return challenge.nonce();
    }
}
