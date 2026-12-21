package com.github.cjfwls2639.fastingtracker.service;

import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;

class PasswordChallengesTest {
    @Test
    void onlyNewestAttemptForThatUserCanSucceedOnce() {
        var challenges = new PasswordChallenges(Clock.systemUTC());
        var first = challenges.issue(7L);
        var second = challenges.issue(7L);
        assertNotEquals(first, second);
        assertThrows(GoogleDeletionFailure.class, () -> challenges.consume(8L));
        assertEquals(second, challenges.consume(7L));
        assertThrows(GoogleDeletionFailure.class, () -> challenges.consume(7L));
    }

    @Test
    void expiresAfterFiveMinutesWithoutSleeping() {
        var now = new AtomicInteger(1000);
        var clock = new Clock() {
            public Instant instant() { return Instant.ofEpochSecond(now.get()); }
            public ZoneId getZone() { return ZoneOffset.UTC; }
            public Clock withZone(ZoneId zone) { return Clock.fixed(instant(), zone); }
        };
        var challenges = new PasswordChallenges(clock);
        challenges.issue(7L);
        now.addAndGet(300);
        assertThrows(GoogleDeletionFailure.class, () -> challenges.consume(7L));
    }

    @Test
    void concurrentSubmissionsConsumeOneChallengeOnce() {
        var challenges = new PasswordChallenges(Clock.systemUTC());
        var proof = challenges.issue(7L);
        long accepted = IntStream.range(0, 16).parallel().filter(i -> {
            try {
                return proof.equals(challenges.consume(7L));
            } catch (GoogleDeletionFailure expected) {
                return false;
            }
        }).count();
        assertEquals(1L, accepted);
    }
}
